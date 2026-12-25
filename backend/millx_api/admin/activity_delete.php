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
if (($user['role'] ?? '') !== 'admin') {
    echo json_encode(["status" => "error", "message" => "Admin access required"]);
    exit;
}

$raw = file_get_contents("php://input");
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_POST;
}

$clearAll = !empty($data['clear_all']);
$activityId = intval($data['activity_id'] ?? $data['id'] ?? 0);

if ($clearAll) {
    if (mysqli_query($conn, "DELETE FROM activity_logs")) {
        echo json_encode(["status" => "success", "message" => "Recent activity history cleared"]);
    } else {
        echo json_encode(["status" => "error", "message" => "Failed to clear activity history"]);
    }
    exit;
}

if ($activityId <= 0) {
    echo json_encode(["status" => "error", "message" => "Activity ID is required"]);
    exit;
}

$stmt = $conn->prepare("DELETE FROM activity_logs WHERE activity_id = ?");
$stmt->bind_param("i", $activityId);
if ($stmt->execute() && $stmt->affected_rows > 0) {
    echo json_encode(["status" => "success", "message" => "Activity removed"]);
} else {
    echo json_encode(["status" => "error", "message" => "Activity not found"]);
}
?>
