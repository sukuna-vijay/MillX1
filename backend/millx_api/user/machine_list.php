<?php
header("Content-Type: application/json");
include '../config/db.php';

$response = array();

if ($conn) {
    $hasDeletedCol = false;
    $colCheck = mysqli_query($conn, "SHOW COLUMNS FROM machines LIKE 'is_deleted'");
    if ($colCheck && mysqli_num_rows($colCheck) > 0) {
        $hasDeletedCol = true;
    }
    // Exact same query as admin/machines_list.php
    $sql = $hasDeletedCol
        ? "SELECT * FROM machines WHERE COALESCE(is_deleted, 0) = 0 ORDER BY id DESC"
        : "SELECT * FROM machines ORDER BY id DESC";
    $result = mysqli_query($conn, $sql);

    if ($result) {
        $machines = array();
        while ($row = mysqli_fetch_assoc($result)) {
            $machines[] = $row;
        }
        echo json_encode($machines);
    } else {
        echo json_encode(array("error" => "Query Failed: " . mysqli_error($conn)));
    }
} else {
    echo json_encode(array("error" => "Database Connection Failed"));
}
?>
