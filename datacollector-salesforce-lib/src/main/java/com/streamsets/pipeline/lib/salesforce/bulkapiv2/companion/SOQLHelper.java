package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import com.sforce.soap.partner.PartnerConnection;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.Bulk2RecordCreator;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2LookupProcessorEnvironment;
import java.util.Iterator;
import java.util.Map;
import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soql.SOQLLexer;
import soql.SOQLParser;

public class SOQLHelper {
   private static final Logger LOG = LoggerFactory.getLogger(SOQLHelper.class);

   public static boolean checkFieldOrderByList(SOQLParser.FieldOrderByListContext fieldOrderByList, String objectName, String fieldName) {
      String objectFieldName = objectName + "." + fieldName;
      String orderByField = fieldOrderByList.fieldOrderByElement(0).fieldElement().getText();
      return orderByField.equalsIgnoreCase(fieldName) || orderByField.equalsIgnoreCase(objectFieldName);
   }

   public static boolean checkConditionExpressions(SOQLParser.ConditionExpressionsContext conditionExpressions, String objectName, String fieldName) {
      String objectFieldName = objectName + "." + fieldName;
      Iterator var4 = conditionExpressions.conditionExpression().iterator();

      SOQLParser.ConditionExpressionContext context;
      do {
         if (!var4.hasNext()) {
            return false;
         }

         context = (SOQLParser.ConditionExpressionContext)var4.next();
         if (context.conditionExpressions() != null && checkConditionExpressions(context.conditionExpressions(), objectName, fieldName)) {
            return true;
         }
      } while(context.fieldExpression() == null);

      String conditionField = context.fieldExpression().fieldElement().getText();
      return conditionField.equalsIgnoreCase(fieldName) || conditionField.equalsIgnoreCase(objectFieldName);
   }

   public static Object getFieldIgnoreCase(Map fields, String column) {
      Object value = null;
      Iterator var3 = fields.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         if (((String)entry.getKey()).equalsIgnoreCase(column)) {
            value = ((Field)entry.getValue()).getValue();
            break;
         }
      }

      return value;
   }

   public static String normalizeQuery(String query) {
      return query.replaceAll("[\n\r\t]", " ");
   }

   public static String prepareQuery(String originalQuery, @NotNull String offset, Bulk2RecordCreator recordCreator, PartnerConnection partnerConnection) {
      String thickQuery = recordCreator.prepareQuery(originalQuery, partnerConnection);
      String templateQuery = normalizeQuery(thickQuery.replaceAll("(?i)\\$\\{offset\\}", offset));
      LOG.debug("Built template query /* {} */ from query /* {} */", templateQuery, originalQuery);
      return templateQuery;
   }

   public static String prepareQuery(String originalQuery, Bulk2LookupConfigBean configuration, Processor.Context context, Bulk2LookupProcessorEnvironment environment) {
      String offsetQuery = null;
      String sobjectType = ForceUtils.getSobjectTypeFromQuery(originalQuery);
      if (environment.getRecordCreator() == null || !sobjectType.equals(environment.getRecordCreator().getSobjectType())) {
         environment.setRecordCreator(new Bulk2RecordCreator(context, configuration, sobjectType));
      }

      if (environment.getRecordCreator().queryHasWildcard(originalQuery)) {
         if (!environment.getRecordCreator().metadataCacheExists()) {
            environment.getRecordCreator().buildMetadataCache(environment.getPartnerConnection());
         }

         offsetQuery = environment.getRecordCreator().expandWildcard(originalQuery);
      } else {
         if (!environment.getRecordCreator().metadataCacheExists()) {
            environment.getRecordCreator().buildMetadataCacheFromQuery(environment.getPartnerConnection(), originalQuery);
         }

         offsetQuery = originalQuery;
      }

      return offsetQuery;
   }

   public static String prepareOffsetQuery(@NotNull String originalQuery, @NotNull String offsetColumn, @NotNull String offset, @NotNull Bulk2RecordCreator recordCreator, @NotNull PartnerConnection partnerConnection) {
      String thickQuery = recordCreator.prepareQuery(originalQuery, partnerConnection);
      SOQLLexer lexer = new SOQLLexer(CharStreams.fromString(thickQuery));
      CommonTokenStream tokens = new CommonTokenStream(lexer);
      SOQLParser parser = new SOQLParser(tokens);
      parser.setErrorHandler(new BailErrorStrategy());
      ParseTree tree = parser.statement();
      ParseTreeWalker walker = new ParseTreeWalker();
      SOQLRewriterListenerForOffset listener = new SOQLRewriterListenerForOffset(tokens, offsetColumn, recordCreator.fixOffset(offsetColumn, offset));
      walker.walk(listener, tree);
      String offsetQuery = normalizeQuery(listener.getRewriter().getText());
      LOG.debug("Built offset query /* {} */ from query /* {} */", offsetQuery, originalQuery);
      return offsetQuery;
   }

   public static String preparePartitionQuery(@NotNull String originalQuery, @NotNull String offsetColumn, @NotNull String initialOffset, @NotNull String finalOffset, boolean ignoreInitialOffset, @NotNull Bulk2RecordCreator recordCreator, @NotNull PartnerConnection partnerConnection) {
      String thickQuery = recordCreator.prepareQuery(originalQuery, partnerConnection);
      SOQLLexer lexer = new SOQLLexer(CharStreams.fromString(thickQuery));
      CommonTokenStream tokens = new CommonTokenStream(lexer);
      SOQLParser parser = new SOQLParser(tokens);
      parser.setErrorHandler(new BailErrorStrategy());
      ParseTree tree = parser.statement();
      ParseTreeWalker walker = new ParseTreeWalker();
      SOQLRewriterListenerForPartition listener = new SOQLRewriterListenerForPartition(tokens, offsetColumn, recordCreator.fixOffset(offsetColumn, initialOffset), recordCreator.fixOffset(offsetColumn, finalOffset), ignoreInitialOffset);
      walker.walk(listener, tree);
      String partitionQuery = normalizeQuery(listener.getRewriter().getText());
      LOG.debug("Built partition query /* {} */ from query /* {} */", partitionQuery, originalQuery);
      return partitionQuery;
   }
}
