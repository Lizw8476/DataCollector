package com.streamsets.datacollector.security.usermgnt;

public abstract class Line {
   private final Type type;
   private String value;

   public Line(Type type, String value) {
      this.type = type;
      this.value = value;
   }

   public Type getType() {
      return this.type;
   }

   public String getValue() {
      return this.value;
   }

   public String getId() {
      return null;
   }

   public static enum Type {
      EMPTY,
      COMMENT,
      USER;

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{EMPTY, COMMENT, USER};
      }
   }
}
