package com.streamsets.pipeline.stage.origin.jdbc.cdc.constants;

public abstract class RecordLabel {
   public static enum Body {
      public final String path;

      private Body(String path) {
         this.path = path;
      }

      // $FF: synthetic method
      private static Body[] $values() {
         return new Body[0];
      }

      public static enum Attribute {
         SUPPORT("supported"),
         PRESENCE("presence");

         public final String attribute;

         private Attribute(String attribute) {
            this.attribute = attribute;
         }

         // $FF: synthetic method
         private static Attribute[] $values() {
            return new Attribute[]{SUPPORT, PRESENCE};
         }
      }
   }

   private abstract static class BodyPrefix {
   }

   public static enum Header {
      public final String path;

      private Header(String path) {
         this.path = path;
      }

      // $FF: synthetic method
      private static Header[] $values() {
         return new Header[0];
      }
   }

   private abstract static class HeaderPrefix {
   }
}
