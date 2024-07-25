package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.ControlSequence;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.ReaderInputStream;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InputStreamConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(InputStreamConsumer.class);
   private static final String CARET = "^";
   private static final String QUOTE = "\"";
   private static final String DOUBLE_QUOTE = "\"\"";
   private static final String CR = "\r";
   private static final String LF = "\n";
   private static final String CR_LF = "\r\n";
   private static final String[] CONTROLS = new String[]{"\r\n", "\n", "\r"};
   private final InputStream stream;
   public final String string;

   public InputStreamConsumer(InputStream stream) throws IOException {
      this.stream = stream;
      if (this.stream != null) {
         this.string = IOUtils.toString(this.stream);
         if (LOG.isTraceEnabled()) {
            LOG.trace("Received input stream: <>{}<>", this.string);
         }
      } else {
         this.string = null;
      }

   }

   public InputStream reader(boolean fixit) throws IOException {
      InputStream reader = new ReaderInputStream(new InputStreamReader(IOUtils.toInputStream(fixit ? this.fixCsv(this.string) : this.string)));
      return reader;
   }

   public String fixCsv(String originalCsv) {
      String header = "";
      String body = "";
      ControlSequence control = this.firstControl(originalCsv);
      String fixedCsv;
      if (control.position > -1) {
         header = originalCsv.substring(0, control.position + control.length);
         if (control.position + control.length < originalCsv.length()) {
            body = originalCsv.substring(control.position + control.length);
         }

         String[] columns = StringUtils.split(header, "^");
         String[] rows = StringUtils.split(body, "^");
         int tokens = 0;
         List fields = new ArrayList();

         for(int i = 0; i < rows.length; ++i) {
            String row = rows[i];
            if (i != 0 && i != rows.length - 1) {
               if (i % (columns.length - 1) == 0) {
                  tokens += 2;
                  fields.add(this.fixCsvSegment(row));
               } else {
                  ++tokens;
                  fields.add(this.fixCsvField(row));
               }
            } else {
               ++tokens;
               fields.add(this.fixCsvEdge(row));
            }
         }

         fixedCsv = header + String.join("^", fields);
      } else {
         fixedCsv = originalCsv;
      }

      if (LOG.isTraceEnabled()) {
         LOG.trace("Fixed CSV stream data from:\n<>{}<>\nto <>{}<>", originalCsv, fixedCsv);
      }

      return fixedCsv;
   }

   public String fixCsvEdge(String edge) {
      return this.fixCsvField(edge);
   }

   public String fixCsvField(String field) {
      String escaped = null;
      boolean quote = false;
      switch (field.length()) {
         case 0:
            escaped = field;
            quote = false;
            break;
         case 1:
            escaped = field.replace("\"", "\"\"");
            quote = true;
            break;
         case 2:
            if (field.startsWith("\"") && field.endsWith("\"")) {
               escaped = field;
               quote = false;
            } else {
               escaped = field.replace("\"", "\"\"");
               quote = true;
            }
            break;
         default:
            if (field.startsWith("\"") && field.endsWith("\"")) {
               escaped = field.substring(1, field.length() - 1).replace("\"", "\"\"");
               quote = true;
            } else {
               escaped = field.replace("\"", "\"\"");
               quote = true;
            }
      }

      if (quote) {
         escaped = "\"" + escaped + "\"";
      }

      return escaped;
   }

   public String fixCsvSegment(String segment) {
      String[] var2 = CONTROLS;
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String control = var2[var4];
         String fields = null;
         fields = this.fixCsvSegment(segment, control, true, true);
         if (fields == null) {
            fields = this.fixCsvSegment(segment, control, true, false);
         }

         if (fields == null) {
            fields = this.fixCsvSegment(segment, control, false, true);
         }

         if (fields == null) {
            fields = this.fixCsvSegment(segment, control, false, false);
         }

         if (fields != null) {
            return fields;
         }
      }

      return segment;
   }

   private String fixCsvSegment(String segment, String control, boolean leftQuoteCheck, boolean rightQuoteCheck) {
      String fields = null;
      String divider = control;
      int rightAdjustment = 0;
      int leftAdjustment = 0;
      if (leftQuoteCheck && segment.startsWith("\"")) {
         ++rightAdjustment;
         divider = "\"" + control;
      }

      if (rightQuoteCheck && segment.endsWith("\"")) {
         --leftAdjustment;
         divider = divider + "\"";
      }

      int center = segment.indexOf(divider);
      if (center > -1) {
         String lefSegment = segment.substring(0, center + rightAdjustment);
         String rightSegment = segment.substring(center + divider.length() + leftAdjustment);
         fields = this.fixCsvField(lefSegment) + control + this.fixCsvField(rightSegment);
      }

      return fields;
   }

   public final ControlSequence firstControl(String sequence) {
      ControlSequence control = null;
      int headerEdgeCRandLF = sequence.indexOf("\r\n");
      int headerEdgeCR = sequence.indexOf("\r");
      int headerEdgeLF = sequence.indexOf("\n");
      if (headerEdgeCRandLF > -1 && (headerEdgeCR > -1 && headerEdgeCRandLF <= headerEdgeLF || headerEdgeCR == -1) && (headerEdgeLF > -1 && headerEdgeCRandLF <= headerEdgeCR || headerEdgeLF == -1)) {
         control = new ControlSequence(headerEdgeCRandLF, 2);
      } else {
         int headerEdgeCRorLF = true;
         int headerEdgeCRorLF;
         if (headerEdgeLF > -1 && headerEdgeCR > -1) {
            headerEdgeCRorLF = Math.min(headerEdgeLF, headerEdgeCR);
         } else {
            headerEdgeCRorLF = Math.max(headerEdgeLF, headerEdgeCR);
         }

         control = new ControlSequence(headerEdgeCRorLF, 1);
      }

      return control;
   }
}
