<?php
// include "../auth/check.php";
include "../config/db.php";

// Use 'prices' table and fetch machine-specific products if machine_id is provided, otherwise general products
$machine_id = isset($_GET['machine_id']) ? intval($_GET['machine_id']) : 0;
if ($machine_id > 0) {
    $sql = "SELECT product_id as id, product_name as name, price, description, unit, image FROM prices WHERE machine_id = $machine_id";
} else {
    $sql = "SELECT product_id as id, product_name as name, price, description, unit, image FROM prices WHERE machine_id IS NULL OR machine_id = 0";
}
$q = mysqli_query($conn, $sql);

$list = [];

if ($q) {
    while($row = mysqli_fetch_assoc($q)){
        $list[] = [
            "id" => $row['id'],
            "name" => $row['name'],
            "price" => $row['price'],
            "unit" => $row['unit'],
            "description" => $row['description'],
            "image" => $row['image'] // Include image path
        ];
    }
}

echo json_encode($list);
?>
