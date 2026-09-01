class Warehouse {
  final int id;
  final String code;
  final String name;

  Warehouse({required this.id, required this.code, required this.name});

  factory Warehouse.fromJson(Map<String, dynamic> json) =>
      Warehouse(id: json['id'] as int, code: json['code'] as String, name: json['name'] as String);
}

class ReceiptLineModel {
  final int id;
  final int itemId;
  final String itemSku;
  final String itemBarcode;
  final String? quantityExpected;
  final String quantityReceived;
  final String quantityPutAway;
  final String lineStatus;

  ReceiptLineModel({
    required this.id,
    required this.itemId,
    required this.itemSku,
    required this.itemBarcode,
    this.quantityExpected,
    required this.quantityReceived,
    required this.quantityPutAway,
    required this.lineStatus,
  });

  double get remainingToPutAway => double.parse(quantityReceived) - double.parse(quantityPutAway);

  factory ReceiptLineModel.fromJson(Map<String, dynamic> json) => ReceiptLineModel(
        id: json['id'] as int,
        itemId: json['itemId'] as int,
        itemSku: json['itemSku'] as String,
        itemBarcode: json['itemBarcode'] as String,
        quantityExpected: json['quantityExpected']?.toString(),
        quantityReceived: json['quantityReceived'].toString(),
        quantityPutAway: json['quantityPutAway'].toString(),
        lineStatus: json['lineStatus'] as String,
      );
}

class ReceiptModel {
  final int id;
  final String receiptNumber;
  final int warehouseId;
  final String? referenceNumber;
  final String? supplierName;
  final String receiptStatus;
  final List<ReceiptLineModel> lines;

  ReceiptModel({
    required this.id,
    required this.receiptNumber,
    required this.warehouseId,
    this.referenceNumber,
    this.supplierName,
    required this.receiptStatus,
    required this.lines,
  });

  factory ReceiptModel.fromJson(Map<String, dynamic> json) => ReceiptModel(
        id: json['id'] as int,
        receiptNumber: json['receiptNumber'] as String,
        warehouseId: json['warehouseId'] as int,
        referenceNumber: json['referenceNumber'] as String?,
        supplierName: json['supplierName'] as String?,
        receiptStatus: json['receiptStatus'] as String,
        lines: (json['lines'] as List).map((e) => ReceiptLineModel.fromJson(e as Map<String, dynamic>)).toList(),
      );
}

class ReceiptLineInput {
  final String itemBarcode;
  final String? quantityExpected;
  final String quantityReceived;

  ReceiptLineInput({required this.itemBarcode, this.quantityExpected, required this.quantityReceived});

  Map<String, dynamic> toJson() => {
        'itemBarcode': itemBarcode,
        if (quantityExpected != null) 'quantityExpected': quantityExpected,
        'quantityReceived': quantityReceived,
      };
}
