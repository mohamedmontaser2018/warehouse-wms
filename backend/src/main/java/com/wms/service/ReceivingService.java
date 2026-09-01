package com.wms.service;

import com.wms.audit.AuditAction;
import com.wms.audit.AuditService;
import com.wms.dto.receiving.CreateReceiptRequest;
import com.wms.dto.receiving.ReceiptLineRequest;
import com.wms.dto.receiving.ReceiptResponse;
import com.wms.entity.Item;
import com.wms.entity.Receipt;
import com.wms.entity.ReceiptLine;
import com.wms.entity.User;
import com.wms.entity.Warehouse;
import com.wms.exception.ResourceNotFoundException;
import com.wms.integration.ExternalWmsClient;
import com.wms.mapper.ReceiptMapper;
import com.wms.repository.ItemRepository;
import com.wms.repository.ReceiptLineRepository;
import com.wms.repository.ReceiptRepository;
import com.wms.repository.UserRepository;
import com.wms.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Receiving: the first step of PO/ASN -> Receiving -> Put Away. A receipt
 * header stands in for the inbound ASN/PO document; each line records what
 * was physically received for one item, ready to be put away (scanned into
 * a locator) by PutAwayService.
 */
@Service
@RequiredArgsConstructor
public class ReceivingService {

    private final ReceiptRepository receiptRepository;
    private final ReceiptLineRepository receiptLineRepository;
    private final WarehouseRepository warehouseRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final ReceiptMapper receiptMapper;
    private final AuditService auditService;
    private final ExternalWmsClient externalWmsClient;

    @Transactional
    @PreAuthorize("hasAuthority('RECEIPT_CREATE')")
    public ReceiptResponse createReceipt(CreateReceiptRequest request, String receivedByUsername) {
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + request.warehouseId()));
        User receivedBy = userRepository.findByUsername(receivedByUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + receivedByUsername));

        Receipt receipt = new Receipt();
        receipt.setWarehouse(warehouse);
        receipt.setReferenceNumber(request.referenceNumber());
        receipt.setSupplierName(request.supplierName());
        receipt.setReceivedBy(receivedBy);
        receipt.setReceiptNumber("RCPT-PENDING-" + System.nanoTime());
        receiptRepository.saveAndFlush(receipt);
        receipt.setReceiptNumber(formatNumber("RCPT", receipt.getId()));
        receiptRepository.saveAndFlush(receipt);

        for (ReceiptLineRequest lineReq : request.lines()) {
            addLine(receipt, lineReq);
        }
        receipt.setReceiptStatus("RECEIVED");

        auditService.record("receipts", receipt.getId(), AuditAction.RECEIPT_POSTED, null, receipt.getReceiptNumber());
        externalWmsClient.pushReceiptPosted(receipt.getId(), receipt.getReceiptNumber());

        Receipt reloaded = receiptRepository.findById(receipt.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Receipt vanished mid-transaction: " + receipt.getId()));
        return receiptMapper.toResponse(reloaded);
    }

    private void addLine(Receipt receipt, ReceiptLineRequest lineReq) {
        Item item = itemRepository.findByBarcode(lineReq.itemBarcode())
                .orElseThrow(() -> new ResourceNotFoundException("No item found for barcode: " + lineReq.itemBarcode()));

        ReceiptLine line = new ReceiptLine();
        line.setReceipt(receipt);
        line.setItem(item);
        line.setQuantityExpected(lineReq.quantityExpected());
        line.setQuantityReceived(lineReq.quantityReceived());
        line.setLineStatus("PENDING_PUTAWAY");
        receiptLineRepository.saveAndFlush(line);
        // Keep the in-memory bidirectional association in sync - see
        // ReceiptService in the ERP SCM sibling project for why this matters:
        // Hibernate won't re-query a brand-new entity's collection just
        // because a child row was inserted through a different repository.
        receipt.getLines().add(line);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('RECEIPT_VIEW')")
    public ReceiptResponse getReceipt(Long id) {
        return receiptMapper.toResponse(receiptRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt not found: " + id)));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAuthority('RECEIPT_VIEW')")
    public List<ReceiptResponse> listByWarehouse(Long warehouseId) {
        return receiptRepository.findByWarehouseId(warehouseId).stream().map(receiptMapper::toResponse).toList();
    }

    private String formatNumber(String prefix, Long id) {
        return prefix + "-" + String.format("%06d", id);
    }
}
