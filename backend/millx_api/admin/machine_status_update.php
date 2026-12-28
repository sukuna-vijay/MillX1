<?php
include_once __DIR__ . "/../auth/check_admin.php";
error_reporting(0);
ini_set('display_errors', 0);

include_once __DIR__ . "/../config/db.php";
include_once __DIR__ . "/../config/activity_helper.php";
include_once __DIR__ . "/../config/fcm_helper.php";

header("Content-Type: application/json");

$data = json_decode(file_get_contents("php://input"), true);
$id             = isset($data['id']) ? intval($data['id']) : 0;
$machine_status = trim($data['status'] ?? '');

if ($id <= 0 || $machine_status === '') {
    echo json_encode(["status" => "error", "message" => "Machine ID and Status required"]);
    exit;
}

try {
    $chk = $conn->prepare("SELECT machine_name FROM machines WHERE id = ? LIMIT 1");
    $chk->bind_param("i", $id);
    $chk->execute();
    $res = $chk->get_result();
    if (!$res || $res->num_rows === 0) {
        $chk->close();
        echo json_encode(["status" => "error", "message" => "Machine not found"]);
        exit;
    }
    $mName = $res->fetch_assoc()['machine_name'] ?? "Machine #$id";
    $chk->close();

    $upd = $conn->prepare("UPDATE machines SET machine_status = ? WHERE id = ?");
    $upd->bind_param("si", $machine_status, $id);
    if ($upd->execute()) {
        $upd->close();
        try {
            logActivity($conn, 'machine_updated', 'Machine Details Updated', "$mName status set to $machine_status", $admin_id ?? null, $id);
            notifyAllCustomers($conn, 'Machine Status Updated', "The machine status ($mName: $machine_status) has been updated. Open MillX to view the latest information.", 'system', $id, 'user_home');
        } catch (Throwable $ignored) {}
        echo json_encode(["status" => "success", "message" => "Machine status updated successfully"]);
    } else {
        $err = $upd->error;
        $upd->close();
        echo json_encode(["status" => "error", "message" => "Update failed: " . $err]);
    }
} catch (Throwable $e) {
    echo json_encode(["status" => "error", "message" => "Update failed: " . $e->getMessage()]);
}
?>
