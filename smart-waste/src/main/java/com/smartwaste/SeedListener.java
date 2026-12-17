package com.smartwaste;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Connection;

/** On startup, if the USERS table is empty, adds demo users (password demo123) and a few sample records. */
@WebListener
public class SeedListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try (Connection c = DB.get()) {
            if (Util.num(c, "SELECT COUNT(*) FROM USERS") > 0) return;
            String pw = Util.hash("demo123");
            Util.insert(c, "INSERT INTO USERS (FullName,Email,CampusRole,PasswordHash) VALUES (?,?,?,?)", "Ahmed Ali", "student@campus.edu", "Student", pw);
            Util.insert(c, "INSERT INTO USERS (FullName,Email,CampusRole,PasswordHash) VALUES (?,?,?,?)", "Admin Sara", "admin@campus.edu", "Administrator", pw);
            Util.insert(c, "INSERT INTO USERS (FullName,Email,CampusRole,PasswordHash) VALUES (?,?,?,?)", "Worker Omar", "worker1@campus.edu", "Worker", pw);
            Util.insert(c, "INSERT INTO USERS (FullName,Email,CampusRole,PasswordHash) VALUES (?,?,?,?)", "Worker Mona", "worker2@campus.edu", "Worker", pw);
            Util.insert(c, "INSERT INTO REWARDS (RewardName,PointsRequired,AvailabilityStatus) VALUES (?,?,?)", "Reusable water bottle", 50, "Available");
            Util.insert(c, "INSERT INTO REWARDS (RewardName,PointsRequired,AvailabilityStatus) VALUES (?,?,?)", "Campus cafeteria voucher", 100, "Available");
            Util.insert(c, "INSERT INTO REWARDS (RewardName,PointsRequired,AvailabilityStatus) VALUES (?,?,?)", "Eco tote bag", 30, "Available");
            long student = Util.num(c, "SELECT UserID FROM USERS WHERE Email='student@campus.edu'");
            long omar = Util.num(c, "SELECT UserID FROM USERS WHERE Email='worker1@campus.edu'");
            long mona = Util.num(c, "SELECT UserID FROM USERS WHERE Email='worker2@campus.edu'");
            String q = "INSERT INTO PICKUP_REQUESTS (UserID,CampusLocation,MaterialType,EstimatedQuantity,PreferredPickupTime,SubmittedAt,RequestStatus) VALUES (?,?,?,?,?,?,?)";
            long r1 = Util.insert(c, q, student, "Main Library", "Metal", 3, "2026-12-01 09:00", "2026-11-30 10:00:00", "Completed");
            long r2 = Util.insert(c, q, student, "Science Building", "Paper", 5, "2026-12-02 10:30", "2026-12-01 08:30:00", "Scheduled");
            Util.insert(c, q, student, "Dormitory A", "Plastic", 4, "2026-12-03 08:00", "2026-12-02 12:15:00", "Submitted");
            String s = "INSERT INTO PICKUP_SCHEDULES (RequestID,WorkerID,PlannedPickupDateTime,ScheduleStatus) VALUES (?,?,?,?)";
            Util.insert(c, s, r1, omar, "2026-12-01 09:00:00", "Completed");
            Util.insert(c, s, r2, mona, "2026-12-02 10:30:00", "Scheduled");
            long col = Util.insert(c, "INSERT INTO COLLECTION_RECORDS (RequestID,WorkerID,CompletedAt,ActualMaterialType,ActualAcceptedWeight,VerificationStatus) VALUES (?,?,?,?,?,?)",
                    r1, omar, "2026-12-01 09:40:00", "Metal", 3.5, "Verified");
            Util.insert(c, "INSERT INTO POINTS_TRANSACTIONS (UserID,CollectionID,RewardID,TransactionType,PointsAmount,TransactionDate,TransactionStatus) VALUES (?,?,NULL,'Earned',?,?,'Completed')",
                    student, col, 35, "2026-12-01 09:41:00");
        } catch (Exception e) {
            System.err.println("Smart Waste: could not seed the database. Is MySQL running and is schema.sql executed? " + e);
        }
    }
}
