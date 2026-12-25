<?php
include "../config/db.php";
header("Content-Type: application/json");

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
$role = mysqli_real_escape_string($conn, $user['role'] ?? 'user');

$listQuery = mysqli_query(
    $conn,
    "SELECT id, user_id, COALESCE(recipient_role, '$role') AS recipient_role, title, message, type, related_record_id, is_read, created_at
     FROM notifications
     WHERE user_id = $user_id
       AND (recipient_role IS NULL OR recipient_role = '$role')
     ORDER BY created_at DESC, id DESC
     LIMIT 50"
);

$res = [];
$unreadCount = 0;
if ($listQuery) {
    while ($r = mysqli_fetch_assoc($listQuery)) {
        $r['id'] = (int)$r['id'];
        $r['user_id'] = (int)$r['user_id'];
        $r['is_read'] = (int)$r['is_read'];
        $r['related_record_id'] = $r['related_record_id'] !== null ? (int)$r['related_record_id'] : null;
        if ($r['is_read'] === 0) {
            $unreadCount++;
        }
        $res[] = $r;
    }
}

echo json_encode([
    "status" => "success",
    "unread_count" => $unreadCount,
    "notifications" => $res
]);
?>
