class CycleCountLineModel {
  final int id;
  final int itemId;
  final String itemSku;
  final int locatorId;
  final String locatorCode;
  final String systemQuantity;
  final String? countedQuantity;
  final String? variance;
  final String lineStatus;

  CycleCountLineModel({
    required this.id,
    required this.itemId,
    required this.itemSku,
    required this.locatorId,
    required this.locatorCode,
    required this.systemQuantity,
    this.countedQuantity,
    this.variance,
    required this.lineStatus,
  });

  factory CycleCountLineModel.fromJson(Map<String, dynamic> json) => CycleCountLineModel(
        id: json['id'] as int,
        itemId: json['itemId'] as int,
        itemSku: json['itemSku'] as String,
        locatorId: json['locatorId'] as int,
        locatorCode: json['locatorCode'] as String,
        systemQuantity: json['systemQuantity'].toString(),
        countedQuantity: json['countedQuantity']?.toString(),
        variance: json['variance']?.toString(),
        lineStatus: json['lineStatus'] as String,
      );
}

/// Mirrors com.wms.dto.cyclecount.CycleCountResponse.
class CycleCountModel {
  final int id;
  final String cycleCountNumber;
  final int warehouseId;
  final String countStatus;
  final List<CycleCountLineModel> lines;

  CycleCountModel({
    required this.id,
    required this.cycleCountNumber,
    required this.warehouseId,
    required this.countStatus,
    required this.lines,
  });

  factory CycleCountModel.fromJson(Map<String, dynamic> json) => CycleCountModel(
        id: json['id'] as int,
        cycleCountNumber: json['cycleCountNumber'] as String,
        warehouseId: json['warehouseId'] as int,
        countStatus: json['countStatus'] as String,
        lines: (json['lines'] as List).map((e) => CycleCountLineModel.fromJson(e as Map<String, dynamic>)).toList(),
      );
}

class CycleCountLineInput {
  final String itemBarcode;
  final int locatorId;

  CycleCountLineInput({required this.itemBarcode, required this.locatorId});

  Map<String, dynamic> toJson() => {'itemBarcode': itemBarcode, 'locatorId': locatorId};
}
