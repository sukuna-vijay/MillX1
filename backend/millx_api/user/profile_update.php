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

$tq = mysqli_query($conn, "SELECT u.id, u.role FROM user_tokens t JOIN users u ON t.user_id = u.id WHERE t.token = '$token' LIMIT 1");
if (!$tq || mysqli_num_rows($tq) === 0) {
    echo json_encode(["status" => "error", "message" => "Invalid or expired token"]);
    exit;
}
$authUser = mysqli_fetch_assoc($tq);
$user_id = intval($authUser['id']);
$role = ($authUser['role'] ?? 'user') === 'admin' ? 'admin' : 'user';

$name    = trim($_POST['name'] ?? '');
$email   = trim($_POST['email'] ?? '');
$phone   = trim($_POST['phone'] ?? '');
$address = trim($_POST['address'] ?? '');

if ($name === '') {
    echo json_encode(["status" => "error", "message" => "Name is required"]);
    exit;
}

if ($email !== '') {
    if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
        echo json_encode(["status" => "error", "message" => "Invalid email address"]);
        exit;
    }
    $dupStmt = $conn->prepare("SELECT id FROM users WHERE email = ? AND id != ? LIMIT 1");
    $dupStmt->bind_param("si", $email, $user_id);
    $dupStmt->execute();
    if ($dupStmt->get_result()->num_rows > 0) {
        echo json_encode(["status" => "error", "message" => "Email already registered to another account"]);
        exit;
    }
}

$new_filename = null;
if (!empty($_FILES['image']['name']) && $_FILES['image']['error'] === UPLOAD_ERR_OK) {
    $allowedExt = ['jpg', 'jpeg', 'png', 'webp'];
    $ext = strtolower(pathinfo($_FILES['image']['name'], PATHINFO_EXTENSION));
    if (!in_array($ext, $allowedExt)) {
        echo json_encode(["status" => "error", "message" => "Invalid image format"]);
        exit;
    }

    if ($_FILES['image']['size'] > 2 * 1024 * 1024) {
        echo json_encode(["status" => "error", "message" => "Image size must be under 2MB"]);
        exit;
    }

    $finfo = finfo_open(FILEINFO_MIME_TYPE);
    $mime = $finfo ? finfo_file($finfo, $_FILES['image']['tmp_name']) : '';
    if ($finfo) finfo_close($finfo);
    $allowedMimes = ['image/jpeg', 'image/png', 'image/webp'];
    if ($mime && !in_array($mime, $allowedMimes)) {
        echo json_encode(["status" => "error", "message" => "Invalid image file type"]);
        exit;
    }

    $dir = "../uploads/profiles/";
    if (!file_exists($dir)) {
        mkdir($dir, 0777, true);
    }

    $new_filename = $role . "_" . $user_id . "_" . time() . "_" . bin2hex(random_bytes(4)) . "." . $ext;
    $target_file = $dir . $new_filename;

    if (!move_uploaded_file($_FILES['image']['tmp_name'], $target_file)) {
        echo json_encode(["status" => "error", "message" => "Failed to upload image"]);
        exit;
    }
}

if ($new_filename !== null && $email !== '') {
    $stmt = $conn->prepare("UPDATE users SET name = ?, email = ?, phone = ?, address = ?, profile_image = ? WHERE id = ?");
    $stmt->bind_param("sssssi", $name, $email, $phone, $address, $new_filename, $user_id);
} elseif ($new_filename !== null) {
    $stmt = $conn->prepare("UPDATE users SET name = ?, phone = ?, address = ?, profile_image = ? WHERE id = ?");
    $stmt->bind_param("ssssi", $name, $phone, $address, $new_filename, $user_id);
} elseif ($email !== '') {
    $stmt = $conn->prepare("UPDATE users SET name = ?, email = ?, phone = ?, address = ? WHERE id = ?");
    $stmt->bind_param("ssssi", $name, $email, $phone, $address, $user_id);
} else {
    $stmt = $conn->prepare("UPDATE users SET name = ?, phone = ?, address = ? WHERE id = ?");
    $stmt->bind_param("sssi", $name, $phone, $address, $user_id);
}

if ($stmt->execute()) {
    $fetch = $conn->prepare("SELECT name, email, phone, address, profile_image FROM users WHERE id = ? LIMIT 1");
    $fetch->bind_param("i", $user_id);
    $fetch->execute();
    $updated_user = $fetch->get_result()->fetch_assoc();

    if (!empty($updated_user['profile_image'])) {
        $updated_user['profile_image'] = "uploads/profiles/" . $updated_user['profile_image'];
    } else {
        $updated_user['profile_image'] = "";
    }

    echo json_encode([
        "status" => "success",
        "message" => "Profile updated successfully",
        "data" => $updated_user
    ]);
} else {
    echo json_encode(["status" => "error", "message" => "Database update failed"]);
}
?>
