<?php
include "../config/db.php";
header("Content-Type: application/json");

$headers = getallheaders();
$authHeader = $headers['Authorization'] ?? $headers['authorization'] ?? '';
$token = (strpos($authHeader, 'Bearer ') === 0) ? substr($authHeader, 7) : trim($authHeader);
$token = mysqli_real_escape_string($conn, $token);

mysqli_query($conn,"DELETE FROM user_tokens WHERE token='$token'");
echo json_encode(["status"=>"success","message"=>"Logged out"]);
?>
