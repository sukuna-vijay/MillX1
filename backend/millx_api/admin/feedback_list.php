<?php
include "../config/db.php";
header("Content-Type: application/json");

if ($_SERVER['REQUEST_METHOD'] !== 'GET' && $_SERVER['REQUEST_METHOD'] !== 'POST') {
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

$tokenQuery = mysqli_query(
    $conn,
    "SELECT u.id, u.role
     FROM user_tokens t
     JOIN users u ON t.user_id = u.id
     WHERE t.token = '$token'"
);

if (!$tokenQuery || mysqli_num_rows($tokenQuery) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}

$user = mysqli_fetch_assoc($tokenQuery);
if (($user['role'] ?? '') !== 'admin') {
    echo json_encode(["status" => "error", "message" => "Access denied. Admin only"]);
    exit;
}

$typeFilter = strtolower(trim($_GET['type'] ?? ''));
$where = "";
if (in_array($typeFilter, ['machine', 'product', 'app'])) {
    $where = "WHERE COALESCE(f.feedback_type, 'app') = '$typeFilter'";
}

$feedbackQuery = mysqli_query(
    $conn,
    "SELECT 
        f.id,
        COALESCE(f.feedback_type, 'app') AS feedback_type,
        f.machine_id,
        f.product_id,
        m.machine_name,
        p.product_name,
        f.rating,
        COALESCE(f.category, 'App Feedback') AS category,
        f.message,
        f.created_at,
        u.name AS user_name,
        u.email AS user_email
     FROM feedback f
     JOIN users u ON f.user_id = u.id
     LEFT JOIN machines m ON f.machine_id = m.id
     LEFT JOIN prices p ON f.product_id = p.product_id
     $where
     ORDER BY f.created_at DESC, f.id DESC"
);

$feedbackList = [];
if ($feedbackQuery) {
    while ($row = mysqli_fetch_assoc($feedbackQuery)) {
        $row['id'] = (int)$row['id'];
        $row['rating'] = (int)$row['rating'];
        $row['machine_id'] = $row['machine_id'] !== null ? (int)$row['machine_id'] : null;
        $row['product_id'] = $row['product_id'] !== null ? (int)$row['product_id'] : null;
        $feedbackList[] = $row;
    }
}

echo json_encode([
    "status" => "success",
    "feedback" => $feedbackList
]);
exit;
?>
