<?php
include_once __DIR__ . "/../auth/check_admin.php";
error_reporting(0);
ini_set('display_errors', 0);

include_once __DIR__ . "/../config/db.php";
include_once __DIR__ . "/../config/activity_helper.php";
header("Content-Type: application/json");

$data = json_decode(file_get_contents("php://input"), true);
$id = isset($data['id']) ? intval($data['id']) : 0;

if ($id <= 0) {
    echo json_encode(["status" => "error", "message" => "Machine ID is required"]);
    exit;
}

try {
    // Unlink machine-associated prices without deleting products or order history
    $unlink = $conn->prepare("UPDATE prices SET machine_id = NULL WHERE machine_id = ?");
    if ($unlink) {
        $unlink->bind_param("i", $id);
        $unlink->execute();
        $unlink->close();
    }

    $del = $conn->prepare("DELETE FROM machines WHERE id = ?");
    $del->bind_param("i", $id);
    if ($del->execute()) {
        $affected = $del->affected_rows;
        $del->close();
        if ($affected > 0) {
            try {
                logActivity($conn, 'machine_deleted', 'Machine Deleted', "Machine #$id removed", $admin_id ?? null, $id);
            } catch (Throwable $ignored) {}
            echo json_encode(["status" => "success", "message" => "Machine deleted successfully"]);
        } else {
            echo json_encode(["status" => "error", "message" => "Machine not found or already deleted"]);
        }
    } else {
        $err = $del->error;
        $del->close();
        echo json_encode(["status" => "error", "message" => "Delete failed: " . $err]);
    }
} catch (Throwable $e) {
    echo json_encode(["status" => "error", "message" => "Delete failed: " . $e->getMessage()]);
}
?>
