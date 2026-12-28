<?php
include_once __DIR__ . "/../auth/check_admin.php";
include "../config/db.php";
include "../config/activity_helper.php";
include "../config/fcm_helper.php";

$name = $_POST['name'] ?? '';
$price = $_POST['price'] ?? '';
$unit = $_POST['unit'] ?? 'kg';
$description = $_POST['description'] ?? '';
$machine_id = isset($_POST['machine_id']) ? intval($_POST['machine_id']) : null;

if(empty($name) || empty($price)){
    echo json_encode(["status"=>"error", "message"=>"Name and Price are required"]);
    exit;
}

$imagePath = null;
if(isset($_FILES['image']) && $_FILES['image']['error'] == 0){
    $target_dir = "../uploads/products/";
    if (!file_exists($target_dir)) {
        mkdir($target_dir, 0777, true);
    }
    $fileName = time() . "_" . basename($_FILES["image"]["name"]);
    $target_file = $target_dir . $fileName;
    if(move_uploaded_file($_FILES["image"]["tmp_name"], $target_file)){
        $imagePath = "uploads/products/" . $fileName;
    }
}

// Insert into prices using correct column names
$sql = "INSERT INTO prices (product_name, description, price, unit, image, machine_id) VALUES (?, ?, ?, ?, ?, ?)";
$stmt = $conn->prepare($sql);
$stmt->bind_param("ssdssi", $name, $description, $price, $unit, $imagePath, $machine_id);

if($stmt->execute()){
     $newProductId = $conn->insert_id;
     // If it's a general product (no machine assigned), automatically add an entry to the stock table
     if (empty($machine_id)) {
         $stock_qty = 0;
         $stmt_stock = $conn->prepare("INSERT INTO stock (product_name, product_quantity, unit, image) VALUES (?, ?, ?, ?)");
         if ($stmt_stock) {
             $stmt_stock->bind_param("sdss", $name, $stock_qty, $unit, $imagePath);
             $stmt_stock->execute();
         }
     }
     logActivity($conn, 'product_added', 'New Product Added', "$name (₹$price/$unit)", null, $newProductId);
     notifyAllCustomers($conn, 'New Product Available', "A new product ($name) has been added to MillX.", 'system', $newProductId, 'products');
     echo json_encode(["status"=>"success", "message"=>"Product added"]);
} else {
     echo json_encode(["status"=>"error", "message"=>$stmt->error]);
}
?>
