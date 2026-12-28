<?php
include_once __DIR__ . "/../auth/check_admin.php";
include "../config/db.php";

echo "Attempting to add 'machine_id' column to 'prices' table...<br>";

// Check if column exists
$check = $conn->query("SHOW COLUMNS FROM prices LIKE 'machine_id'");
if ($check && $check->num_rows == 0) {
    $sql = "ALTER TABLE prices ADD COLUMN machine_id INT(11) DEFAULT NULL AFTER product_id";
    if ($conn->query($sql)) {
        echo "Successfully added 'machine_id' column.<br>";
    } else {
        echo "Error adding column: " . $conn->error . "<br>";
    }
} else {
    echo "Column 'machine_id' already exists.<br>";
}

// Add index for performance
$indexCheck = $conn->query("SHOW INDEX FROM prices WHERE Key_name = 'idx_machine_id'");
if ($indexCheck && $indexCheck->num_rows == 0) {
    if ($conn->query("CREATE INDEX idx_machine_id ON prices(machine_id)")) {
        echo "Successfully added index on 'machine_id'.<br>";
    }
}

echo "Migration complete.";
?>
