package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.time.LocalDateTime;

public class LocalDateTimeWindow {
   private final LocalDateTime left;
   private final LocalDateTime right;

   public LocalDateTimeWindow(LocalDateTime left, LocalDateTime right) {
      this.left = left;
      this.right = right;
   }

   public LocalDateTime getLeft() {
      return this.left;
   }

   public LocalDateTime getRight() {
      return this.right;
   }

   public boolean consistent() {
      return !this.right.isBefore(this.left);
   }

   public boolean overlaps(LocalDateTimeWindow localDateTimeWindow) {
      return this.intersects(localDateTimeWindow) || localDateTimeWindow.intersects(this);
   }

   public boolean intersects(LocalDateTimeWindow localDateTimeRange) {
      if (localDateTimeRange.getLeft().isAfter(localDateTimeRange.getRight())) {
         return false;
      } else {
         return (localDateTimeRange.left.isAfter(this.getLeft()) || localDateTimeRange.left.isEqual(this.getLeft())) && (localDateTimeRange.left.isBefore(this.getRight()) || localDateTimeRange.left.isEqual(this.getRight())) || (localDateTimeRange.right.isAfter(this.getLeft()) || localDateTimeRange.right.isEqual(this.getLeft())) && (localDateTimeRange.right.isBefore(this.getRight()) || localDateTimeRange.right.isEqual(this.getRight()));
      }
   }

   public String toString() {
      return "left" + '=' + '\'' + this.getLeft().toString() + '\'' + ',' + "right" + '=' + '\'' + this.getRight().toString() + '\'';
   }
}
