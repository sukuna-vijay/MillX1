<?php
error_reporting(0);
ini_set('display_errors', 0);

include_once __DIR__ . "/../config/db.php";
header("Content-Type: application/json");

$headers = function_exists('getallheaders') ? getallheaders() : [];

$auth = '';
if (isset($headers['Authorization'])) {
    $auth = $headers['Authorization'];
} elseif (isset($headers['authorization'])) {
    $auth = $headers['authorization'];
} elseif (!empty($_SERVER['HTTP_AUTHORIZATION'])) {
    $auth = $_SERVER['HTTP_AUTHORIZATION'];
} elseif (!empty($_SERVER['REDIRECT_HTTP_AUTHORIZATION'])) {
    $auth = $_SERVER['REDIRECT_HTTP_AUTHORIZATION'];
}

if ($auth === '') {
    http_response_code(401);
    echo json_encode(array(
        "status" => "error",
        "message" => "Authorization token missing"
    ));
    exit;
}

$token = trim(str_replace("Bearer", "", $auth));
$tokenEsc = mysqli_real_escape_string($conn, $token);

$q = mysqli_query($conn,
    "SELECT t.user_id, u.role FROM user_tokens t JOIN users u ON t.user_id = u.id WHERE t.token='$tokenEsc' LIMIT 1"
);

if (!$q || mysqli_num_rows($q) === 0) {
    http_response_code(401);
    echo json_encode(array(
        "status" => "error",
        "message" => "Unauthorized admin"
    ));
    exit;
}

$res = mysqli_fetch_assoc($q);
if (($res['role'] ?? '') !== 'admin') {
    http_response_code(403);
    echo json_encode(array(
        "status" => "error",
        "message" => "Access denied. Admin only"
    ));
    exit;
}

$admin_id = $res['user_id'];
?>
