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

$q = mysqli_query(
    $conn,
    "SELECT u.role
     FROM user_tokens t
     JOIN users u ON t.user_id = u.id
     WHERE t.token = '$token'"
);

if (!$q || mysqli_num_rows($q) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}

$role = mysqli_fetch_assoc($q)['role'] ?? '';
if ($role !== 'admin') {
    echo json_encode(["status" => "error", "message" => "Admin access required"]);
    exit;
}

$raw = file_get_contents("php://input");
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_POST;
}
$feedbackId = intval($data['id'] ?? $data['feedback_id'] ?? 0);

if ($feedbackId <= 0) {
    echo json_encode(["status" => "error", "message" => "Feedback ID is required"]);
    exit;
}

$stmt = $conn->prepare("DELETE FROM feedback WHERE id = ?");
$stmt->bind_param("i", $feedbackId);
if ($stmt->execute() && $stmt->affected_rows > 0) {
    echo json_encode(["status" => "success", "message" => "Feedback deleted successfully"]);
} else {
    echo json_encode(["status" => "error", "message" => "Feedback not found or could not be deleted"]);
}
?>
