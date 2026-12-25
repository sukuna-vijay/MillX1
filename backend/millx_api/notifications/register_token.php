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
$role = $user['role'] ?? 'user';

$raw = file_get_contents("php://input");
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_POST;
}
$fcmToken = trim($data['fcm_token'] ?? '');

if ($fcmToken === '') {
    echo json_encode(["status" => "error", "message" => "fcm_token is required"]);
    exit;
}

$stmt = $conn->prepare(
    "INSERT INTO fcm_tokens (user_id, role, fcm_token)
     VALUES (?, ?, ?)
     ON DUPLICATE KEY UPDATE role = VALUES(role), updated_at = NOW()"
);
$stmt->bind_param("iss", $user_id, $role, $fcmToken);

if ($stmt->execute()) {
    echo json_encode(["status" => "success", "message" => "FCM token registered"]);
} else {
    echo json_encode(["status" => "error", "message" => "Failed to register token"]);
}
?>
