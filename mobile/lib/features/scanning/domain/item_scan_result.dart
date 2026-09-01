/// Mirrors com.wms.dto.common.ItemDto.
class ScannedItem {
  final int id;
  final String sku;
  final String barcode;
  final String name;
  final String? description;
  final String uom;
  final String? category;

  ScannedItem({
    required this.id,
    required this.sku,
    required this.barcode,
    required this.name,
    this.description,
    required this.uom,
    this.category,
  });

  factory ScannedItem.fromJson(Map<String, dynamic> json) => ScannedItem(
        id: json['id'] as int,
        sku: json['sku'] as String,
        barcode: json['barcode'] as String,
        name: json['name'] as String,
        description: json['description'] as String?,
        uom: json['uom'] as String,
        category: json['category'] as String?,
      );
}

/// Mirrors com.wms.dto.inventory.OnhandDto - one row of on-hand for the
/// scanned item at one locator.
class OnhandLocation {
  final int locatorId;
  final String locatorCode;
  final String subinventoryCode;
  final String quantity;
  final String allocatedQuantity;
  final String availableQuantity;

  OnhandLocation({
    required this.locatorId,
    required this.locatorCode,
    required this.subinventoryCode,
    required this.quantity,
    required this.allocatedQuantity,
    required this.availableQuantity,
  });

  factory OnhandLocation.fromJson(Map<String, dynamic> json) => OnhandLocation(
        locatorId: json['locatorId'] as int,
        locatorCode: json['locatorCode'] as String,
        subinventoryCode: json['subinventoryCode'] as String,
        quantity: json['quantity'].toString(),
        allocatedQuantity: json['allocatedQuantity'].toString(),
        availableQuantity: json['availableQuantity'].toString(),
      );
}

/// Mirrors com.wms.dto.inventory.ItemScanResponse - what GET
/// /api/items/scan/{barcode} returns: scan ITEM-10021 -> item details +
/// on-hand + locator(s). This is the payload the whole scanning feature
/// exists to fetch and render.
class ItemScanResult {
  final ScannedItem item;
  final String totalOnHand;
  final String totalAvailable;
  final List<OnhandLocation> onhandByLocator;

  ItemScanResult({
    required this.item,
    required this.totalOnHand,
    required this.totalAvailable,
    required this.onhandByLocator,
  });

  factory ItemScanResult.fromJson(Map<String, dynamic> json) => ItemScanResult(
        item: ScannedItem.fromJson(json['item'] as Map<String, dynamic>),
        totalOnHand: json['totalOnHand'].toString(),
        totalAvailable: json['totalAvailable'].toString(),
        onhandByLocator: (json['onhandByLocator'] as List)
            .map((e) => OnhandLocation.fromJson(e as Map<String, dynamic>))
            .toList(),
      );
}
