<?php
include_once __DIR__ . "/../auth/check_admin.php";
error_reporting(0);
ini_set('display_errors', 0);

include_once __DIR__ . "/../config/db.php";
include_once __DIR__ . "/../config/activity_helper.php";
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode(["status" => "error", "message" => "Invalid request method"]);
    exit;
}

$machine_name = trim($_POST['name'] ?? '');
if ($machine_name === '') {
    $json = json_decode(file_get_contents("php://input"), true);
    if (is_array($json)) {
        $machine_name = trim($json['name'] ?? '');
        $_POST = array_merge($_POST, $json);
    }
}

if ($machine_name === '') {
    echo json_encode(["status" => "error", "message" => "Machine name is required"]);
    exit;
}

$machine_status = trim($_POST['status'] ?? 'Running');
if ($machine_status === '') $machine_status = 'Running';
$min_capacity = (isset($_POST['min']) && is_numeric(trim((string)$_POST['min']))) ? intval($_POST['min']) : 0;
$max_capacity = (isset($_POST['max']) && is_numeric(trim((string)$_POST['max']))) ? intval($_POST['max']) : 0;
$unit         = trim($_POST['unit'] ?? 'KG/HR');
$description  = trim($_POST['description'] ?? '');

$image_path = "";
if (isset($_FILES['image']) && $_FILES['image']['error'] === UPLOAD_ERR_OK) {
    $target_dir = __DIR__ . "/../uploads/machines/";
    if (!is_dir($target_dir) && !mkdir($target_dir, 0777, true)) {
        echo json_encode(["status" => "error", "message" => "Failed to create uploads directory"]);
        exit;
    }
    $ext = strtolower(pathinfo($_FILES["image"]["name"], PATHINFO_EXTENSION));
    $allowed = ['jpg', 'jpeg', 'png', 'webp'];
    if (!in_array($ext, $allowed, true)) {
        echo json_encode(["status" => "error", "message" => "Invalid image format"]);
        exit;
    }
    $new_filename = "machine_" . uniqid() . "." . $ext;
    if (move_uploaded_file($_FILES["image"]["tmp_name"], $target_dir . $new_filename)) {
        $image_path = "uploads/machines/" . $new_filename;
    } else {
        echo json_encode(["status" => "error", "message" => "Failed to upload image"]);
        exit;
    }
}

try {
    $dupStmt = $conn->prepare(
        "SELECT id, image FROM machines WHERE machine_name = ? AND min_capacity = ? AND max_capacity = ? AND unit = ? AND description = ? AND created_at >= (NOW() - INTERVAL 5 SECOND) ORDER BY id DESC LIMIT 1"
    );
    $dupStmt->bind_param("siiss", $machine_name, $min_capacity, $max_capacity, $unit, $description);
    $dupStmt->execute();
    $dupRes = $dupStmt->get_result();
    if ($dupRow = $dupRes->fetch_assoc()) {
        $dupStmt->close();
        echo json_encode([
            "status" => "success",
            "message" => "Machine added successfully",
            "id" => intval($dupRow['id']),
            "image" => $dupRow['image']
        ]);
        exit;
    }
    $dupStmt->close();

    $stmt = $conn->prepare(
        "INSERT INTO machines (machine_name, machine_status, min_capacity, max_capacity, unit, description, image) VALUES (?, ?, ?, ?, ?, ?, ?)"
    );
    $stmt->bind_param("ssiisss", $machine_name, $machine_status, $min_capacity, $max_capacity, $unit, $description, $image_path);
    if ($stmt->execute()) {
        $newId = intval($stmt->insert_id);
        $stmt->close();
        try {
            logActivity($conn, 'machine_added', 'New Machine Added', "$machine_name ($machine_status)", $admin_id ?? null, $newId);
        } catch (Throwable $ignored) {}
        echo json_encode([
            "status" => "success",
            "message" => "Machine added successfully",
            "id" => $newId,
            "image" => $image_path
        ]);
    } else {
        $err = $stmt->error;
        $stmt->close();
        echo json_encode(["status" => "error", "message" => "Failed to add machine: " . $err]);
    }
} catch (Throwable $e) {
    echo json_encode(["status" => "error", "message" => "Database error: " . $e->getMessage()]);
}
?>
