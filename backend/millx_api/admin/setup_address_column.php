<?php
include_once __DIR__ . "/../auth/check_admin.php";
include '../config/db.php';

if ($conn) {
    $sql = "ALTER TABLE orders ADD COLUMN address TEXT NULL AFTER quantity";
    if ($conn->query($sql) === TRUE) {
        echo json_encode(["status" => "success", "message" => "address column added"]);
    } else {
        echo json_encode(["status" => "error", "message" => $conn->error]);
    }
} else {
    echo json_encode(["status" => "error", "message" => "DB Connection Failed"]);
}
?>
