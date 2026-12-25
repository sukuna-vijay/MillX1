<?php
include "../config/db.php";
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    echo json_encode(["status" => "error", "message" => "Invalid request method"]);
    exit;
}

$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);

if ($token === '') {
    echo json_encode(["status" => "error", "message" => "Authorization token required"]);
    exit;
}

$q = mysqli_query($conn, "SELECT u.id, u.role FROM user_tokens t JOIN users u ON t.user_id = u.id WHERE t.token = '$token' LIMIT 1");
if (!$q || mysqli_num_rows($q) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}
$user = mysqli_fetch_assoc($q);
$user_id = intval($user['id']);
$role = ($user['role'] ?? 'user') === 'admin' ? 'admin' : 'user';

$raw = file_get_contents("php://input");
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_POST;
}

$clearAll = !empty($data['clear_all']);
$notifId = intval($data['id'] ?? $data['notification_id'] ?? 0);

if ($clearAll) {
    $stmt = $conn->prepare("DELETE FROM notifications WHERE user_id = ? AND (recipient_role IS NULL OR recipient_role = ?)");
    $stmt->bind_param("is", $user_id, $role);
    if ($stmt->execute()) {
        echo json_encode(["status" => "success", "message" => "All notifications cleared"]);
    } else {
        echo json_encode(["status" => "error", "message" => "Failed to clear notifications"]);
    }
    exit;
}

if ($notifId <= 0) {
    echo json_encode(["status" => "error", "message" => "Notification ID is required"]);
    exit;
}

$stmt = $conn->prepare("DELETE FROM notifications WHERE id = ? AND user_id = ? AND (recipient_role IS NULL OR recipient_role = ?)");
$stmt->bind_param("iis", $notifId, $user_id, $role);
if ($stmt->execute() && $stmt->affected_rows > 0) {
    echo json_encode(["status" => "success", "message" => "Notification deleted"]);
} else {
    echo json_encode(["status" => "error", "message" => "Notification not found or access denied"]);
}
?>
