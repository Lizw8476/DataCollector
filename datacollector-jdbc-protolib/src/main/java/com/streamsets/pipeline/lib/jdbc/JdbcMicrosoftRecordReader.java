package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.operation.UnsupportedOperationAction;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcMicrosoftRecordReader extends JdbcRecordReader {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcRecordReader.class);

   public int getOperationFromRecord(Record record, int defaultOpCode, UnsupportedOperationAction unsupportedAction, List errorRecords) {
      int opCode = -1;
      String op = null;

      try {
         op = record.getHeader().getAttribute("sdc.operation.type");
         if (StringUtils.isBlank(op)) {
            if (record.has(MSOperationCode.getOpField())) {
               int intOp = record.get(MSOperationCode.getOpField()).getValueAsInteger();
               opCode = MSOperationCode.convertToJDBCCode(intOp);
            }
         } else {
            opCode = JDBCOperationType.convertToIntCode(op);
         }

         if (opCode == -1) {
            opCode = defaultOpCode;
         }
      } catch (UnsupportedOperationException | NumberFormatException var8) {
         LOG.debug("Operation obtained from record is not supported: {}. Handle by UnsupportedOpertaionAction {}.", new Object[]{var8.getMessage(), unsupportedAction.getLabel(), var8});
         switch (unsupportedAction) {
            case DISCARD:
               LOG.debug("Discarding record with unsupported operation {}", op);
               break;
            case SEND_TO_ERROR:
               LOG.debug("Sending record to error due to unsupported operation {}", op);
               errorRecords.add(new OnRecordErrorException(record, JdbcErrors.JDBC_70, new Object[]{op}));
               break;
            case USE_DEFAULT:
               opCode = defaultOpCode;
               break;
            default:
               LOG.debug("Sending record to error due to unknown operation: {}", op);
         }
      }

      return opCode;
   }
}
