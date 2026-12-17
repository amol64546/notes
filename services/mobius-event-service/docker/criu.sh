#!/bin/bash

# Define variables
SPRING_APPLICATION_NAME="${SPRING_APPLICATION_NAME}"
CRIU_DUMP_DIR="/mnt/data/${SPRING_APPLICATION_NAME}"

# Main script execution

# Step 1: Attempt to restore from an existing CRIU dump
if [ -d "${CRIU_DUMP_DIR}" ] && [ "$(ls -A ${CRIU_DUMP_DIR})" ]; then
    echo "Restoring from existing CRIU dump..."
    mkdir -p /mnt/data/heapdump/$POD_NAME
    cp -r "${CRIU_DUMP_DIR}/tmp/" / || { echo "Failed to copy tmp directory for restore"; exit 1; }
    criu restore -D "${CRIU_DUMP_DIR}" --tcp-close --shell-job -v5 -o /mnt/data/restore.log
    RESTORE_STATUS=$?

    if [ $RESTORE_STATUS -eq 0 ]; then
        echo "Restore succeeded."
        exit 0  # Exit script after successful restore
    else
        echo "Restore failed. Removing existing CRIU dump and starting fresh..."
        rm -rf "${CRIU_DUMP_DIR:?}/"*  # Remove contents of the dump directory
    fi
else
    echo "No existing CRIU dump found, starting fresh."
    rm -rf "${CRIU_DUMP_DIR:?}/"*  # Remove contents of the dump directory
fi

# Step 2: Start the Java process
echo "Starting Java process..."
mkdir -p /mnt/data/heapdump/$POD_NAME
/opt/zulu21.38.21-ca-crac-jre21.0.5-linux_x64/bin/java $JVM_OPTIONS -jar "${SPRING_APPLICATION_NAME}.jar" &
JAVA_PID=$!

# Wait for the Java process to start
sleep 120  # Adjust this value as needed

# Check if the Java process is still running
if ps -p "$JAVA_PID" > /dev/null; then
    echo "Java process started with PID: $JAVA_PID"
else
    echo "Failed to start Java process."
    exit 1
fi

# Step 3: Create the CRIU dump directory if it doesn't exist
if [ ! -d "${CRIU_DUMP_DIR}" ]; then
    echo "Creating CRIU dump directory: ${CRIU_DUMP_DIR}"
    mkdir -p "${CRIU_DUMP_DIR}" || { echo "Failed to create CRIU dump directory"; exit 1; }
fi

# Step 4: Attempt to create a new CRIU dump
MAX_RETRIES=5
RETRY_COUNT=0

while [ $RETRY_COUNT -lt $MAX_RETRIES ]; do
    echo "Creating new CRIU dump (Attempt $((RETRY_COUNT + 1))/$MAX_RETRIES)..."
    # Copy /tmp contents if necessary
    cp -r /tmp "${CRIU_DUMP_DIR}/tmp" || { echo "Failed to copy /tmp"; exit 1; }

    # Perform CRIU dump
    criu dump -t "$JAVA_PID" -D "${CRIU_DUMP_DIR}" --shell-job --leave-running --tcp-close -v5 -o "/mnt/data/dump.log"
    DUMP_STATUS=$?

    if [ $DUMP_STATUS -eq 0 ]; then
        echo "CRIU dump succeeded."
        ls -l "${CRIU_DUMP_DIR}"  # List the contents of the dump directory
        break  # Exit loop on success
    else
        echo "CRIU dump failed. Check /mnt/data/dump.log for details."
        RETRY_COUNT=$((RETRY_COUNT + 1))
        if [ $RETRY_COUNT -ge $MAX_RETRIES ]; then
            echo "Maximum number of retries reached. Exiting."
            exit 1
        fi
        sleep 10  # Delay before retrying
    fi
done

# Final message indicating that the script has completed successfully
echo "Script completed successfully."
exit 0
