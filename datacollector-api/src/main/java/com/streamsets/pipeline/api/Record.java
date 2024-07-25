package com.streamsets.pipeline.api;

import java.util.List;
import java.util.Set;

public interface Record {
   Header getHeader();

   Field get();

   Field set(Field var1);

   Field get(String var1);

   Field delete(String var1);

   boolean has(String var1);

   /** @deprecated */
   @Deprecated
   Set getFieldPaths();

   Set getEscapedFieldPaths();

   List getEscapedFieldPathsOrdered();

   default Field set(String fieldPath, Field newField) {
      return this.set(fieldPath, newField, false);
   }

   Field set(String var1, Field var2, boolean var3);

   void forEachField(FieldVisitor var1) throws StageException;

   public interface Header {
      String getStageCreator();

      String getSourceId();

      String getTrackingId();

      String getPreviousTrackingId();

      String getStagesPath();

      byte[] getRaw();

      String getRawMimeType();

      Set getAttributeNames();

      String getAttribute(String var1);

      void setAttribute(String var1, String var2);

      void deleteAttribute(String var1);

      String getErrorDataCollectorId();

      String getErrorPipelineName();

      String getErrorCode();

      String getErrorMessage();

      default String getHumanReadableMessage() {
         return "";
      }

      default String getTechnicalMessage() {
         return "";
      }

      default String getRemediationSteps() {
         return "";
      }

      String getErrorStage();

      String getErrorStageLabel();

      long getErrorTimestamp();

      String getErrorStackTrace();

      String getErrorJobId();

      String getErrorJobName();
   }
}
