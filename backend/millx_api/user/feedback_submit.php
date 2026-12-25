<?php
include "../config/db.php";
include "../config/activity_helper.php";
include "../config/fcm_helper.php";
header("Content-Type: application/json");

$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);
$q = mysqli_query($conn, "SELECT user_id FROM user_tokens WHERE token='$token'");
if (!$q || mysqli_num_rows($q) == 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}
$user_id = intval(mysqli_fetch_assoc($q)['user_id']);

$raw = file_get_contents("php://input");
$data = json_decode($raw, true);
if (!is_array($data)) {
    $data = $_POST;
}

$rating = intval($data['rating'] ?? 5);
if ($rating < 1 || $rating > 5) {
    $rating = 5;
}

$feedbackType = strtolower(trim($data['feedback_type'] ?? 'app'));
if (!in_array($feedbackType, ['machine', 'product', 'app'])) {
    $feedbackType = 'app';
}

$machineId = isset($data['machine_id']) && intval($data['machine_id']) > 0 ? intval($data['machine_id']) : null;
$productId = isset($data['product_id']) && intval($data['product_id']) > 0 ? intval($data['product_id']) : null;

$category = trim($data['category'] ?? '');
if ($category === '') {
    if ($feedbackType === 'machine') $category = 'Machine Feedback';
    elseif ($feedbackType === 'product') $category = 'Product Feedback';
    else $category = 'App Feedback';
}

$message = trim($data['message'] ?? '');
if ($message === '') {
    echo json_encode(["status" => "error", "message" => "Feedback message is required"]);
    exit;
}

if ($feedbackType === 'machine' && $machineId === null) {
    echo json_encode(["status" => "error", "message" => "Please select a machine"]);
    exit;
}
if ($feedbackType === 'product' && $productId === null) {
    echo json_encode(["status" => "error", "message" => "Please select a product"]);
    exit;
}

// Prevent duplicate rapid submissions within 10 seconds
$dupStmt = $conn->prepare("SELECT id FROM feedback WHERE user_id = ? AND feedback_type = ? AND message = ? AND created_at > DATE_SUB(NOW(), INTERVAL 10 SECOND) LIMIT 1");
$dupStmt->bind_param("iss", $user_id, $feedbackType, $message);
$dupStmt->execute();
if ($dupStmt->get_result()->num_rows > 0) {
    echo json_encode(["status" => "error", "message" => "Feedback already submitted"]);
    exit;
}

$stmt = $conn->prepare("INSERT INTO feedback (user_id, feedback_type, machine_id, product_id, rating, category, message) VALUES (?, ?, ?, ?, ?, ?, ?)");
$stmt->bind_param("isiiiss", $user_id, $feedbackType, $machineId, $productId, $rating, $category, $message);
if ($stmt->execute()) {
    $fbId = $conn->insert_id;
    logActivity($conn, 'new_feedback', 'New Feedback Received', "[$category] $message", $user_id, $fbId);
    notifyAllAdmins(
        $conn,
        'New Feedback Received',
        "A customer submitted $category ($rating/5). Open Feedback to review it.",
        'alert',
        $fbId,
        'admin_feedback'
    );
    echo json_encode(["status" => "success", "message" => "Feedback submitted successfully"]);
} else {
    echo json_encode(["status" => "error", "message" => "Failed to submit feedback"]);
}
?>
