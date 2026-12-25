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

$q = mysqli_query($conn, "SELECT user_id FROM user_tokens WHERE token = '$token' LIMIT 1");
if (!$q || mysqli_num_rows($q) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}
$user_id = intval(mysqli_fetch_assoc($q)['user_id']);

$raw = file_get_contents("php://input");
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_POST;
}

$notification_id = intval($data['id'] ?? $data['notification_id'] ?? 0);

if ($notification_id > 0) {
    $stmt = $conn->prepare("UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?");
    $stmt->bind_param("ii", $notification_id, $user_id);
    $ok = $stmt->execute();
} else {
    $stmt = $conn->prepare("UPDATE notifications SET is_read = 1 WHERE user_id = ?");
    $stmt->bind_param("i", $user_id);
    $ok = $stmt->execute();
}

if ($ok) {
    echo json_encode(["status" => "success", "message" => "Marked as read"]);
} else {
    echo json_encode(["status" => "error", "message" => "Failed to update notification"]);
}
?>
