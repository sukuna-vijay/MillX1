<?php
include "../config/db.php";
header("Content-Type: application/json");

$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);

$authUserId = 0;
if ($token !== '') {
    $tq = mysqli_query($conn, "SELECT user_id FROM user_tokens WHERE token = '$token' LIMIT 1");
    if ($tq && mysqli_num_rows($tq) > 0) {
        $authUserId = intval(mysqli_fetch_assoc($tq)['user_id']);
    }
}

$user_id = $authUserId > 0 ? $authUserId : intval($_GET['user_id'] ?? 0);
if ($user_id <= 0) {
    echo json_encode(["status" => "error", "message" => "Unauthorized"]);
    exit;
}

$stmt = $conn->prepare("SELECT name, email, phone, address, profile_image FROM users WHERE id = ? LIMIT 1");
$stmt->bind_param("i", $user_id);
$stmt->execute();
$res = $stmt->get_result();

if ($res->num_rows === 0) {
    echo json_encode(["status" => "error", "message" => "User not found"]);
    exit;
}

$user = $res->fetch_assoc();
if (!empty($user['profile_image'])) {
    $user['profile_image'] = "uploads/profiles/" . $user['profile_image'];
} else {
    $user['profile_image'] = "";
}

echo json_encode([
    "status" => "success",
    "data" => $user
]);
?>
