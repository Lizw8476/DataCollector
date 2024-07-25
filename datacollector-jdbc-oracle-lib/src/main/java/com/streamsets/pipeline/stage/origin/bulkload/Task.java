package com.streamsets.pipeline.stage.origin.bulkload;

import java.util.StringJoiner;

public class Task {
   private String tableName;
   private String schemaName;
   private String firstRowID;
   private String lastRowID;
   private long count;
   private TaskStatus status;
   private Long objectId;
   private long firstBlock;
   private long lastBlock;
   private String currentPointer;
   private String blockFirstRowID;
   private String blockLastRowID;
   private boolean isFirstElement;
   private boolean isLastElement;
   static final String OFFSET_SEPARATOR = "::";

   Task(String tableName, String schemaName) {
      this.tableName = tableName;
      this.schemaName = schemaName;
      this.status = TaskStatus.NOT_STARTED;
   }

   Task(Task oldTask, Long lastBlock) {
      this.tableName = oldTask.getTableName();
      this.schemaName = oldTask.getSchemaName();
      this.firstRowID = oldTask.getFirstRowID();
      this.lastRowID = oldTask.getLastRowID();
      this.currentPointer = oldTask.getCurrentPointer();
      this.status = TaskStatus.NOT_STARTED;
      this.objectId = oldTask.getObjectId();
      this.lastBlock = lastBlock;
   }

   String getTableName() {
      return this.tableName;
   }

   public void setTableName(String tableName) {
      this.tableName = tableName;
   }

   public String getSchemaName() {
      return this.schemaName;
   }

   public void setSchemaName(String schemaName) {
      this.schemaName = schemaName;
   }

   String getFirstRowID() {
      return this.firstRowID;
   }

   void setFirstRowID(String firstRowID) {
      this.firstRowID = firstRowID;
   }

   String getLastRowID() {
      return this.lastRowID;
   }

   void setLastRowID(String lastRowID) {
      this.lastRowID = lastRowID;
   }

   Long getCount() {
      return this.count;
   }

   void setCount(Long count) {
      this.count = count;
   }

   String getCurrentPointer() {
      return this.currentPointer;
   }

   void setCurrentPointer(String currentPointer) {
      this.currentPointer = currentPointer;
   }

   TaskStatus getStatus() {
      return this.status;
   }

   void setStatus(TaskStatus status) {
      this.status = status;
   }

   Long getObjectId() {
      return this.objectId;
   }

   void setObjectId(Long objectId) {
      this.objectId = objectId;
   }

   Long getFirstBlock() {
      return this.firstBlock;
   }

   void setFirstBlock(Long firstBlock) {
      this.firstBlock = firstBlock;
   }

   Long getLastBlock() {
      return this.lastBlock;
   }

   void setLastBlock(Long lastBlock) {
      this.lastBlock = lastBlock;
   }

   boolean isFirstElement() {
      return this.isFirstElement;
   }

   void setFirstElement(boolean firstElement) {
      if (firstElement) {
         this.setFirstBlock(0L);
      }

      this.isFirstElement = firstElement;
   }

   boolean isLastElement() {
      return this.isLastElement;
   }

   void setLastElement(boolean lastElement) {
      this.isLastElement = lastElement;
   }

   String getBlockFirstRowID() {
      return this.blockFirstRowID;
   }

   void setBlockFirstRowID(String blockFirstRowID) {
      this.blockFirstRowID = blockFirstRowID;
   }

   String getBlockLastRowID() {
      return this.blockLastRowID;
   }

   void setBlockLastRowID(String blockLastRowID) {
      this.blockLastRowID = blockLastRowID;
   }

   public String toString() {
      return (new StringJoiner("::")).add(this.getTableName()).add(this.getSchemaName()).add(String.valueOf(this.getObjectId())).add(this.getFirstRowID()).add(this.getLastRowID()).add(String.valueOf(this.getCount())).add(String.valueOf(this.getFirstBlock())).add(String.valueOf(this.getLastBlock())).add(this.getBlockFirstRowID()).add(this.getBlockLastRowID()).add(this.getCurrentPointer()).add(this.getStatus().toString()).add(String.valueOf(this.isFirstElement())).add(String.valueOf(this.isLastElement())).toString();
   }

   public boolean equals(Object obj) {
      if (!(obj instanceof Task)) {
         return false;
      } else {
         return this == obj ? true : this.isTheSameAs((Task)obj);
      }
   }

   public int hashCode() {
      return this.tableName.hashCode() ^ this.schemaName.hashCode() ^ this.objectId.hashCode();
   }

   boolean isTheSameAs(Task task) {
      return this.getTableName().equals(task.getTableName()) && this.getSchemaName().equals(task.getSchemaName()) && this.getObjectId().equals(task.getObjectId()) && this.getCount().equals(task.getCount()) && this.getFirstRowID().equals(task.getFirstRowID()) && this.getLastRowID().equals(task.getLastRowID()) && this.getFirstBlock().equals(task.getFirstBlock()) && this.getLastBlock().equals(task.getLastBlock()) && this.getBlockFirstRowID().equals(task.getBlockFirstRowID()) && this.getBlockLastRowID().equals(task.getBlockLastRowID()) && this.isFirstElement() == task.isFirstElement() && this.isLastElement() == task.isLastElement();
   }
}
