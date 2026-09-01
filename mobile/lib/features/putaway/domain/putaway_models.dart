class SubinventoryModel {
  final int id;
  final int warehouseId;
  final String code;
  final String name;

  SubinventoryModel({required this.id, required this.warehouseId, required this.code, required this.name});

  factory SubinventoryModel.fromJson(Map<String, dynamic> json) => SubinventoryModel(
        id: json['id'] as int,
        warehouseId: json['warehouseId'] as int,
        code: json['code'] as String,
        name: json['name'] as String,
      );
}

class LocatorModel {
  final int id;
  final int subinventoryId;
  final String code;
  final String? maxCapacity;
  final String currentQuantity;

  LocatorModel({
    required this.id,
    required this.subinventoryId,
    required this.code,
    this.maxCapacity,
    required this.currentQuantity,
  });

  factory LocatorModel.fromJson(Map<String, dynamic> json) => LocatorModel(
        id: json['id'] as int,
        subinventoryId: json['subinventoryId'] as int,
        code: json['code'] as String,
        maxCapacity: json['maxCapacity']?.toString(),
        currentQuantity: json['currentQuantity'].toString(),
      );
}

/// Mirrors com.wms.dto.putaway.PutAwayResponse - what the backend hands
/// back after a successful guarded put-away (capacity check + atomic
/// on-hand upsert both already applied).
class PutAwayResultModel {
  final int itemId;
  final String itemSku;
  final int locatorId;
  final String locatorCode;
  final String quantityPutAway;
  final String onhandQuantity;
  final String locatorCurrentQuantity;
  final String? locatorMaxCapacity;

  PutAwayResultModel({
    required this.itemId,
    required this.itemSku,
    required this.locatorId,
    required this.locatorCode,
    required this.quantityPutAway,
    required this.onhandQuantity,
    required this.locatorCurrentQuantity,
    this.locatorMaxCapacity,
  });

  factory PutAwayResultModel.fromJson(Map<String, dynamic> json) => PutAwayResultModel(
        itemId: json['itemId'] as int,
        itemSku: json['itemSku'] as String,
        locatorId: json['locatorId'] as int,
        locatorCode: json['locatorCode'] as String,
        quantityPutAway: json['quantityPutAway'].toString(),
        onhandQuantity: json['onhandQuantity'].toString(),
        locatorCurrentQuantity: json['locatorCurrentQuantity'].toString(),
        locatorMaxCapacity: json['locatorMaxCapacity']?.toString(),
      );
}
