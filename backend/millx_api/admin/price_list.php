<?php
include "../config/db.php";
header("Content-Type: application/json");

// Capture machine_id
$machine_id = isset($_GET['machine_id']) ? intval($_GET['machine_id']) : 0;
if ($machine_id > 0) {
    $where = " WHERE machine_id = $machine_id";
} else {
    $where = " WHERE machine_id IS NULL OR machine_id = 0";
}

$sql = "SELECT product_id as id, product_name as name, price, description, unit, image FROM prices" . $where;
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
            "image" => $row['image']
        ];
    }
}

// Clear any accidental output (whitespace etc) before JSON
if (ob_get_length()) ob_clean();
echo json_encode($list);
exit;
