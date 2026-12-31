
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `CHECKPOINT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `CHECKPOINT` (
  `CheckpointID` int(11) NOT NULL AUTO_INCREMENT,
  `CheckpointName` varchar(100) NOT NULL,
  `CheckpointType` varchar(20) NOT NULL,
  `Location` varchar(150) NOT NULL,
  `RequiredStaffPerShift` int(11) NOT NULL,
  `IsActive` tinyint(1) NOT NULL DEFAULT 1,
  `Notes` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`CheckpointID`),
  UNIQUE KEY `CheckpointName` (`CheckpointName`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `GUARD_LEAVE`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `GUARD_LEAVE` (
  `LeaveID` int(11) NOT NULL AUTO_INCREMENT,
  `GuardID` int(11) NOT NULL,
  `LeaveType` varchar(30) NOT NULL,
  `StartDate` date NOT NULL,
  `EndDate` date NOT NULL,
  `Reason` varchar(255) DEFAULT NULL,
  `RecordedBy` int(11) NOT NULL,
  `RecordedAt` datetime NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`LeaveID`),
  KEY `fk_leave_guard` (`GuardID`),
  KEY `fk_leave_user` (`RecordedBy`),
  CONSTRAINT `fk_leave_guard` FOREIGN KEY (`GuardID`) REFERENCES `SECURITY_GUARD` (`GuardID`),
  CONSTRAINT `fk_leave_user` FOREIGN KEY (`RecordedBy`) REFERENCES `USER_ACCOUNT` (`UserID`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `ROSTER_APPROVAL`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ROSTER_APPROVAL` (
  `ApprovalID` int(11) NOT NULL AUTO_INCREMENT,
  `WeekID` int(11) NOT NULL,
  `ApprovedBy` int(11) NOT NULL,
  `Decision` varchar(20) NOT NULL,
  `Remarks` varchar(255) DEFAULT NULL,
  `DecisionAt` datetime NOT NULL,
  PRIMARY KEY (`ApprovalID`),
  KEY `fk_appr_week` (`WeekID`),
  KEY `fk_appr_user` (`ApprovedBy`),
  CONSTRAINT `fk_appr_user` FOREIGN KEY (`ApprovedBy`) REFERENCES `USER_ACCOUNT` (`UserID`),
  CONSTRAINT `fk_appr_week` FOREIGN KEY (`WeekID`) REFERENCES `ROSTER_WEEK` (`WeekID`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `ROSTER_ASSIGNMENT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ROSTER_ASSIGNMENT` (
  `AssignmentID` int(11) NOT NULL AUTO_INCREMENT,
  `WeekID` int(11) NOT NULL,
  `GuardID` int(11) NOT NULL,
  `ShiftID` int(11) NOT NULL,
  `CheckpointID` int(11) NOT NULL,
  `DutyDate` date NOT NULL,
  `AssignmentSource` varchar(20) NOT NULL DEFAULT 'Generated',
  `CreatedAt` datetime NOT NULL DEFAULT current_timestamp(),
  `UpdatedAt` datetime NOT NULL,
  PRIMARY KEY (`AssignmentID`),
  UNIQUE KEY `uq_guard_date_shift` (`GuardID`,`DutyDate`,`ShiftID`),
  KEY `idx_week_date_shift_post` (`WeekID`,`DutyDate`,`ShiftID`,`CheckpointID`),
  KEY `fk_asg_shift` (`ShiftID`),
  KEY `fk_asg_post` (`CheckpointID`),
  CONSTRAINT `fk_asg_guard` FOREIGN KEY (`GuardID`) REFERENCES `SECURITY_GUARD` (`GuardID`),
  CONSTRAINT `fk_asg_post` FOREIGN KEY (`CheckpointID`) REFERENCES `CHECKPOINT` (`CheckpointID`),
  CONSTRAINT `fk_asg_shift` FOREIGN KEY (`ShiftID`) REFERENCES `SHIFT` (`ShiftID`),
  CONSTRAINT `fk_asg_week` FOREIGN KEY (`WeekID`) REFERENCES `ROSTER_WEEK` (`WeekID`)
) ENGINE=InnoDB AUTO_INCREMENT=1009 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `ROSTER_WEEK`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ROSTER_WEEK` (
  `WeekID` int(11) NOT NULL AUTO_INCREMENT,
  `WeekStartDate` date NOT NULL,
  `WeekEndDate` date NOT NULL,
  `RuleID` int(11) NOT NULL,
  `CreatedBy` int(11) NOT NULL,
  `Status` varchar(20) NOT NULL DEFAULT 'Draft',
  `GeneratedAt` datetime DEFAULT NULL,
  `PublishedAt` datetime DEFAULT NULL,
  PRIMARY KEY (`WeekID`),
  UNIQUE KEY `WeekStartDate` (`WeekStartDate`),
  KEY `fk_week_rule` (`RuleID`),
  KEY `fk_week_user` (`CreatedBy`),
  CONSTRAINT `fk_week_rule` FOREIGN KEY (`RuleID`) REFERENCES `SCHEDULING_RULE` (`RuleID`),
  CONSTRAINT `fk_week_user` FOREIGN KEY (`CreatedBy`) REFERENCES `USER_ACCOUNT` (`UserID`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `SCHEDULING_RULE`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `SCHEDULING_RULE` (
  `RuleID` int(11) NOT NULL AUTO_INCREMENT,
  `RuleName` varchar(100) NOT NULL,
  `TargetShiftsPerGuard` int(11) NOT NULL,
  `MaxShiftsPerGuard` int(11) NOT NULL,
  `TargetPerShiftType` int(11) NOT NULL,
  `TargetRestDays` int(11) NOT NULL,
  `MaxSamePostPerWeek` int(11) NOT NULL,
  `IsActive` tinyint(1) NOT NULL DEFAULT 1,
  `UpdatedBy` int(11) NOT NULL,
  `UpdatedAt` datetime NOT NULL,
  PRIMARY KEY (`RuleID`),
  UNIQUE KEY `RuleName` (`RuleName`),
  KEY `fk_rule_user` (`UpdatedBy`),
  CONSTRAINT `fk_rule_user` FOREIGN KEY (`UpdatedBy`) REFERENCES `USER_ACCOUNT` (`UserID`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `SECURITY_GUARD`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `SECURITY_GUARD` (
  `GuardID` int(11) NOT NULL AUTO_INCREMENT,
  `UserID` int(11) NOT NULL,
  `StaffNo` varchar(30) NOT NULL,
  `Phone` varchar(20) DEFAULT NULL,
  `JoinDate` date NOT NULL,
  `EmploymentStatus` varchar(20) NOT NULL DEFAULT 'Active',
  `Notes` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`GuardID`),
  UNIQUE KEY `UserID` (`UserID`),
  UNIQUE KEY `StaffNo` (`StaffNo`),
  CONSTRAINT `fk_guard_user` FOREIGN KEY (`UserID`) REFERENCES `USER_ACCOUNT` (`UserID`)
) ENGINE=InnoDB AUTO_INCREMENT=39 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `SHIFT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `SHIFT` (
  `ShiftID` int(11) NOT NULL AUTO_INCREMENT,
  `ShiftCode` char(1) NOT NULL,
  `ShiftName` varchar(30) NOT NULL,
  `StartTime` time NOT NULL,
  `EndTime` time NOT NULL,
  PRIMARY KEY (`ShiftID`),
  UNIQUE KEY `ShiftCode` (`ShiftCode`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `USER_ACCOUNT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `USER_ACCOUNT` (
  `UserID` int(11) NOT NULL AUTO_INCREMENT,
  `Username` varchar(50) NOT NULL,
  `PasswordHash` varchar(255) NOT NULL,
  `FullName` varchar(100) NOT NULL,
  `Email` varchar(150) NOT NULL,
  `Role` varchar(20) NOT NULL,
  `AccountStatus` varchar(20) NOT NULL DEFAULT 'Active',
  `CreatedAt` datetime NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`UserID`),
  UNIQUE KEY `Username` (`Username`),
  UNIQUE KEY `Email` (`Email`)
) ENGINE=InnoDB AUTO_INCREMENT=41 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


