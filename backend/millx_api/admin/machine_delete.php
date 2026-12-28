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

    $deletedOrArchived = false;
    $actionMessage = "Machine deleted successfully";

    try {
        $del = $conn->prepare("DELETE FROM machines WHERE id = ?");
        $del->bind_param("i", $id);
        if ($del->execute()) {
            $deletedOrArchived = ($del->affected_rows > 0);
        }
        $del->close();
    } catch (Throwable $fkEx) {
        // Historical orders (orders_ibfk_2) prevent hard DELETE; safely archive instead
        $colCheck = mysqli_query($conn, "SHOW COLUMNS FROM machines LIKE 'is_deleted'");
        if ($colCheck && mysqli_num_rows($colCheck) === 0) {
            mysqli_query($conn, "ALTER TABLE machines ADD COLUMN is_deleted TINYINT(1) NOT NULL DEFAULT 0");
        }
        $arch = $conn->prepare("UPDATE machines SET is_deleted = 1 WHERE id = ?");
        if ($arch) {
            $arch->bind_param("i", $id);
            if ($arch->execute()) {
                $deletedOrArchived = ($arch->affected_rows > 0);
                $actionMessage = "Machine removed (historical orders preserved)";
            }
            $arch->close();
        }
    }

    if ($deletedOrArchived) {
        try {
            logActivity($conn, 'machine_deleted', 'Machine Deleted', "Machine #$id removed", $admin_id ?? null, $id);
        } catch (Throwable $ignored) {}
        echo json_encode(["status" => "success", "message" => $actionMessage]);
    } else {
        echo json_encode(["status" => "error", "message" => "Machine not found or already deleted"]);
    }
} catch (Throwable $e) {
    echo json_encode(["status" => "error", "message" => "Delete failed: " . $e->getMessage()]);
}
?>
