class AllocationModel {
  final int locatorId;
  final String locatorCode;
  final String quantity;

  AllocationModel({required this.locatorId, required this.locatorCode, required this.quantity});

  factory AllocationModel.fromJson(Map<String, dynamic> json) => AllocationModel(
        locatorId: json['locatorId'] as int,
        locatorCode: json['locatorCode'] as String,
        quantity: json['quantity'].toString(),
      );
}

class PickOrderLineModel {
  final int id;
  final int itemId;
  final String itemSku;
  final String itemBarcode;
  final String quantityRequested;
  final String quantityAllocated;
  final String quantityPicked;
  final String lineStatus;
  final List<AllocationModel> allocations;

  PickOrderLineModel({
    required this.id,
    required this.itemId,
    required this.itemSku,
    required this.itemBarcode,
    required this.quantityRequested,
    required this.quantityAllocated,
    required this.quantityPicked,
    required this.lineStatus,
    required this.allocations,
  });

  factory PickOrderLineModel.fromJson(Map<String, dynamic> json) => PickOrderLineModel(
        id: json['id'] as int,
        itemId: json['itemId'] as int,
        itemSku: json['itemSku'] as String,
        itemBarcode: json['itemBarcode'] as String,
        quantityRequested: json['quantityRequested'].toString(),
        quantityAllocated: json['quantityAllocated'].toString(),
        quantityPicked: json['quantityPicked'].toString(),
        lineStatus: json['lineStatus'] as String,
        allocations: (json['allocations'] as List).map((e) => AllocationModel.fromJson(e as Map<String, dynamic>)).toList(),
      );
}

/// Mirrors com.wms.dto.pick.PickOrderResponse.
class PickOrderModel {
  final int id;
  final String pickOrderNumber;
  final int warehouseId;
  final String orderType;
  final String pickStatus;
  final List<PickOrderLineModel> lines;

  PickOrderModel({
    required this.id,
    required this.pickOrderNumber,
    required this.warehouseId,
    required this.orderType,
    required this.pickStatus,
    required this.lines,
  });

  factory PickOrderModel.fromJson(Map<String, dynamic> json) => PickOrderModel(
        id: json['id'] as int,
        pickOrderNumber: json['pickOrderNumber'] as String,
        warehouseId: json['warehouseId'] as int,
        orderType: json['orderType'] as String,
        pickStatus: json['pickStatus'] as String,
        lines: (json['lines'] as List).map((e) => PickOrderLineModel.fromJson(e as Map<String, dynamic>)).toList(),
      );
}

class PickOrderLineInput {
  final String itemBarcode;
  final String quantityRequested;

  PickOrderLineInput({required this.itemBarcode, required this.quantityRequested});

  Map<String, dynamic> toJson() => {'itemBarcode': itemBarcode, 'quantityRequested': quantityRequested};
}
