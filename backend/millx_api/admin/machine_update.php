<?php
include_once __DIR__ . "/../auth/check_admin.php";
error_reporting(0);
ini_set('display_errors', 0);

include_once __DIR__ . "/../config/db.php";
include_once __DIR__ . "/../config/activity_helper.php";
include_once __DIR__ . "/../config/fcm_helper.php";

header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode(["status" => "error", "message" => "Invalid request method"]);
    exit;
}

$id             = isset($_POST['id']) ? intval($_POST['id']) : 0;
$machine_name   = isset($_POST['name']) ? trim($_POST['name']) : '';
$machine_status = isset($_POST['status']) ? trim($_POST['status']) : '';
$min            = (isset($_POST['min']) && is_numeric(trim($_POST['min']))) ? intval($_POST['min']) : 0;
$max            = (isset($_POST['max']) && is_numeric(trim($_POST['max']))) ? intval($_POST['max']) : 0;
$unit           = isset($_POST['unit']) ? trim($_POST['unit']) : '';
$description    = isset($_POST['description']) ? trim($_POST['description']) : '';

if ($id === 0 || $machine_name === '') {
    echo json_encode([
        "status" => "error",
        "message" => "Machine ID and Name required"
    ]);
    exit;
}

$image_url = null;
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
    $new_filename = "machine_" . $id . "_" . time() . "." . $ext;
    if (move_uploaded_file($_FILES["image"]["tmp_name"], $target_dir . $new_filename)) {
        $image_url = "uploads/machines/" . $new_filename;
    } else {
        echo json_encode(["status" => "error", "message" => "Failed to upload file"]);
        exit;
    }
}

try {
    if ($image_url !== null) {
        $stmt = $conn->prepare(
            "UPDATE machines SET machine_name = ?, machine_status = ?, min_capacity = ?, max_capacity = ?, unit = ?, description = ?, image = ? WHERE id = ?"
        );
        $stmt->bind_param("ssiisssi", $machine_name, $machine_status, $min, $max, $unit, $description, $image_url, $id);
    } else {
        $stmt = $conn->prepare(
            "UPDATE machines SET machine_name = ?, machine_status = ?, min_capacity = ?, max_capacity = ?, unit = ?, description = ? WHERE id = ?"
        );
        $stmt->bind_param("ssiissi", $machine_name, $machine_status, $min, $max, $unit, $description, $id);
    }

    if ($stmt->execute()) {
        $stmt->close();
        try {
            logActivity($conn, 'machine_updated', 'Machine Details Updated', "$machine_name ($machine_status)", $admin_id ?? null, $id);
            notifyAllCustomers($conn, 'Machine Status Updated', "The machine status ($machine_name: $machine_status) has been updated. Open MillX to view the latest information.", 'system', $id, 'user_home');
        } catch (Throwable $ignored) {
            // Non-fatal logging/push failure should not fail the machine update
        }
        echo json_encode([
            "status" => "success",
            "message" => "Machine updated successfully",
            "image_update" => ($image_url !== null)
        ]);
    } else {
        $err = $stmt->error;
        $stmt->close();
        echo json_encode([
            "status" => "error",
            "message" => "Update failed: " . $err
        ]);
    }
} catch (Throwable $e) {
    echo json_encode([
        "status" => "error",
        "message" => "Update failed: " . $e->getMessage()
    ]);
}
?>
