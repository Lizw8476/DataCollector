package com.streamsets.pipeline.stage.destination.hdfs.writer;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.hdfs.common.Errors;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

public class PathResolver {
   private static final String VALIDATE_CONTEXT = "validateContext";
   private static final String DATE_CONTEXT = "dateContext";
   private static final String TIME_UNIT = "timeUnit";
   private static final String TIME_INCREMENT_VALUE = "timeIncrement";
   private static final String[] FUNCTION_NAMES = new String[]{"YYYY() or YY()", "MM()", "DD()", "hh()", "mm()", "ss()"};
   private static final int[] UNITS_ORDERED = new int[]{1, 2, 5, 11, 12, 13};
   private static final Map VALID_UNITS = ImmutableMap.builder().put("hh", 23).put("mm", 59).put("ss", 59).build();
   private static final Map UNIT_TO_CALENDAR = ImmutableMap.builder().put("YYYY", 1).put("MM", 2).put("DD", 5).put("hh", 11).put("mm", 12).put("ss", 13).build();
   private final Stage.Context context;
   private final String pathTemplate;
   private int incrementUnit;
   private int incrementValue;
   private final TimeZone timeZone;
   private final ELVars elVars;
   private final ELEval freqEdgeElEval;
   private final ELEval pathEval;
   private boolean validated;

   public PathResolver(Stage.Context context, String config, String pathTemplate, TimeZone timeZone) {
      this.context = context;
      this.pathTemplate = pathTemplate;
      this.timeZone = timeZone;
      this.elVars = context.createELVars();
      this.freqEdgeElEval = context.createELEval(config, new Class[]{FrequencyEdgeEL.class});
      this.pathEval = context.createELEval(config);
   }

   public boolean validate(String group, String config, String qualifiedConfigName, List issues) {
      int previousIssuesCount = issues.size();
      int[] validationInfo = new int[12];
      ELVars elVars = this.context.createELVars();
      elVars.addContextVariable("validateContext", validationInfo);
      ELEval elEval = this.context.createELEval(config, new Class[]{ValidateEL.class});

      try {
         RecordEL.setRecordInContext(elVars, this.context.createRecord("validateDirPathTemplate"));
         elEval.eval(elVars, this.pathTemplate, String.class);
         boolean consecutive = true;

         for(int i = 0; i < 6; ++i) {
            if (validationInfo[i] == 0) {
               consecutive = false;
            } else if (!consecutive) {
               issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_29, new Object[]{FUNCTION_NAMES[i], FUNCTION_NAMES[i - 1]}));
               break;
            }
         }

         if (validationInfo[6] > 1) {
            issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_30, new Object[0]));
         }

         if (validationInfo[7] > 0) {
            issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_31, new Object[0]));
         }

         if (validationInfo[8] > 0) {
            issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_32, new Object[]{validationInfo[8]}));
         }

         if (validationInfo[9] > 0 && validationInfo[9] < validationInfo[11]) {
            issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_33, new Object[]{validationInfo[8]}));
         } else if (validationInfo[9] > 0) {
            if ((validationInfo[9] == 13 || validationInfo[9] == 12) && 60 % validationInfo[10] != 0) {
               issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_34, new Object[0]));
            }

            if (validationInfo[9] == 11 && 24 % validationInfo[10] != 0) {
               issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_34, new Object[0]));
            }

            if (validationInfo[9] == 13 && validationInfo[5] > 1) {
               issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_36, new Object[0]));
            }

            if (validationInfo[9] == 12 && validationInfo[4] > 1) {
               issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_37, new Object[0]));
            }

            if (validationInfo[9] == 11 && validationInfo[3] > 1) {
               issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_38, new Object[0]));
            }
         }
      } catch (ELEvalException var12) {
         issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_20, new Object[]{var12.toString()}));
      }

      this.validated = issues.size() - previousIssuesCount == 0;
      if (this.validated) {
         try {
            this.incrementUnit = this.evaluateTimeIncrementUnit(config);
            this.incrementValue = this.evaluateTimeIncrementValue(config);
         } catch (ELEvalException var11) {
            issues.add(this.context.createConfigIssue(group, qualifiedConfigName, Errors.HADOOPFS_35, new Object[]{var11.toString()}));
            this.validated = false;
         }
      }

      return this.validated;
   }

   public Date getFloorDate(Date date) {
      return this.getDate(date, true);
   }

   public Date getCeilingDate(Date date) {
      return this.getDate(date, false);
   }

   public Date getDate(Date date, boolean floorDate) {
      Utils.checkState(this.validated, Utils.formatL("PathTemplateEL for '{}' must be validated", new Object[]{this.pathTemplate}));
      DateContext dc = new DateContext(date, this.timeZone);
      this.elVars.addContextVariable("dateContext", dc);

      try {
         this.freqEdgeElEval.eval(this.elVars, this.pathTemplate, String.class);
      } catch (ELEvalException var6) {
         throw new RuntimeException(Utils.format("Unexpected exception: {}", new Object[]{var6.toString()}), var6);
      }

      this.elVars.addContextVariable("dateContext", null);
      if (!dc.noDate) {
         int rangeEdgeCorrection = floorDate ? 0 : 1;

         int frequencyRangeEdge;
         for(frequencyRangeEdge = 0; frequencyRangeEdge < UNITS_ORDERED.length; ++frequencyRangeEdge) {
            if (UNITS_ORDERED[frequencyRangeEdge] > this.incrementUnit) {
               dc.adjusted.set(UNITS_ORDERED[frequencyRangeEdge], dc.adjusted.getMinimum(UNITS_ORDERED[frequencyRangeEdge]));
            }
         }

         dc.adjusted.set(14, 0);
         if (dc.frequency > 1) {
            if (dc.frequencyUnit == 0) {
               throw new IllegalStateException(Utils.format("Unknown error every() function in path template seems to have an invalid unit: {}", new Object[]{this.pathTemplate}));
            }

            frequencyRangeEdge = (dc.adjusted.get(dc.frequencyUnit) / dc.frequency + rangeEdgeCorrection) * dc.frequency;
            dc.adjusted.set(dc.frequencyUnit, dc.adjusted.getMinimum(dc.frequencyUnit));
            dc.adjusted.add(dc.frequencyUnit, frequencyRangeEdge);
         } else {
            dc.adjusted.add(this.incrementUnit, rangeEdgeCorrection);
         }

         if (!floorDate) {
            dc.adjusted.add(14, -1);
         }

         date = dc.adjusted.getTime();
      } else {
         date = null;
      }

      return date;
   }

   String resolvePath(Date date, Record record) throws StageException {
      try {
         ELVars vars = this.context.createELVars();
         RecordEL.setRecordInContext(vars, record);
         date = this.getFloorDate(date);
         if (date != null) {
            Calendar calendar = Calendar.getInstance(this.timeZone);
            calendar.setTime(date);
            TimeEL.setCalendarInContext(vars, calendar);
         }

         return (String)this.pathEval.eval(vars, this.pathTemplate, String.class);
      } catch (ELEvalException var5) {
         throw new StageException(Errors.HADOOPFS_02, new Object[]{this.pathTemplate, var5.toString(), var5});
      }
   }

   private int evaluateTimeIncrementUnit(String config) throws ELEvalException {
      ELVars elVars = this.context.createELVars();
      elVars.addVariable("timeUnit", 0);
      ELEval elEval = this.context.createELEval(config, new Class[]{TimeIncrementUnitEL.class});
      RecordEL.setRecordInContext(elVars, this.context.createRecord("validateDirPathTemplate"));
      elEval.eval(elVars, this.pathTemplate, String.class);
      return (Integer)elVars.getVariable("timeUnit");
   }

   private int evaluateTimeIncrementValue(String config) throws ELEvalException {
      ELVars elVars = this.context.createELVars();
      elVars.addVariable("timeIncrement", 1);
      ELEval elEval = this.context.createELEval(config, new Class[]{TimeIncrementUnitEL.class});
      RecordEL.setRecordInContext(elVars, this.context.createRecord("validateDirPathTemplate"));
      elEval.eval(elVars, this.pathTemplate, String.class);
      return (Integer)elVars.getVariable("timeIncrement");
   }

   public int getTimeIncrementUnit() {
      return this.incrementUnit;
   }

   public int getTimeIncrementValue() {
      return this.incrementValue;
   }

   public static class FrequencyEdgeEL {
      private FrequencyEdgeEL() {
      }

      private static void revertUnit(int unit) {
         DateContext context = (DateContext)ELEval.getVariablesInScope().getContextVariable("dateContext");
         context.noDate = false;
         context.revert(unit);
      }

      @ElFunction(
         name = "YYYY"
      )
      public static String YYYY() {
         ((DateContext)ELEval.getVariablesInScope().getContextVariable("dateContext")).noDate = false;
         return "YYYY";
      }

      @ElFunction(
         name = "YY"
      )
      public static String YY() {
         return YYYY();
      }

      @ElFunction(
         name = "MM"
      )
      public static String MM() {
         revertUnit(2);
         return "MM";
      }

      @ElFunction(
         name = "DD"
      )
      public static String DD() {
         revertUnit(5);
         return "DD";
      }

      @ElFunction(
         name = "hh"
      )
      public static String hh() {
         revertUnit(11);
         return "hh";
      }

      @ElFunction(
         name = "mm"
      )
      public static String mm() {
         revertUnit(12);
         return "mm";
      }

      @ElFunction(
         name = "ss"
      )
      public static String ss() {
         revertUnit(13);
         return "ss";
      }

      @ElFunction(
         name = "every"
      )
      public static String every(@ElParam("value") int value, @ElParam("unit") String unit) {
         DateContext context = (DateContext)ELEval.getVariablesInScope().getContextVariable("dateContext");
         context.noDate = false;
         context.frequency = value;
         context.frequencyUnit = (Integer)PathResolver.UNIT_TO_CALENDAR.get(unit);
         return "";
      }
   }

   public static class ValidateEL {
      private ValidateEL() {
      }

      private static int[] getFunctionsUsage() {
         return (int[])ELEval.getVariablesInScope().getContextVariable("validateContext");
      }

      @ElFunction(
         name = "YYYY"
      )
      public static String YYYY() {
         int var10002 = getFunctionsUsage()[0]++;
         getFunctionsUsage()[11] = Math.max(getFunctionsUsage()[11], 1);
         return "YYYY";
      }

      @ElFunction(
         name = "YY"
      )
      public static String YY() {
         return YYYY();
      }

      @ElFunction(
         name = "MM"
      )
      public static String MM() {
         int var10002 = getFunctionsUsage()[1]++;
         getFunctionsUsage()[11] = Math.max(getFunctionsUsage()[11], 2);
         return "MM";
      }

      @ElFunction(
         name = "DD"
      )
      public static String DD() {
         int var10002 = getFunctionsUsage()[2]++;
         getFunctionsUsage()[11] = Math.max(getFunctionsUsage()[11], 5);
         return "DD";
      }

      @ElFunction(
         name = "hh"
      )
      public static String hh() {
         int var10002 = getFunctionsUsage()[3]++;
         getFunctionsUsage()[11] = Math.max(getFunctionsUsage()[11], 11);
         return "hh";
      }

      @ElFunction(
         name = "mm"
      )
      public static String mm() {
         int var10002 = getFunctionsUsage()[4]++;
         getFunctionsUsage()[11] = Math.max(getFunctionsUsage()[11], 12);
         return "mm";
      }

      @ElFunction(
         name = "ss"
      )
      public static String ss() {
         int var10002 = getFunctionsUsage()[5]++;
         getFunctionsUsage()[11] = Math.max(getFunctionsUsage()[11], 13);
         return "ss";
      }

      @ElFunction(
         name = "every"
      )
      public static String every(@ElParam("value") int value, @ElParam("unit") String unit) {
         ++getFunctionsUsage()[6];
         if (!PathResolver.VALID_UNITS.containsKey(unit)) {
            getFunctionsUsage()[7] = 1;
         } else if (value >= 1 && value <= (Integer)PathResolver.VALID_UNITS.get(unit)) {
            getFunctionsUsage()[9] = (Integer)PathResolver.UNIT_TO_CALENDAR.get(unit);
            getFunctionsUsage()[10] = value;
         } else {
            getFunctionsUsage()[8] = (Integer)PathResolver.VALID_UNITS.get(unit);
         }

         return "";
      }
   }

   private static class DateContext {
      private final Calendar original;
      private final Calendar adjusted;
      private boolean noDate = true;
      private int frequency;
      private int frequencyUnit;

      public DateContext(Date date, TimeZone timeZone) {
         this.original = Calendar.getInstance(timeZone);
         this.original.setTime(date);
         this.adjusted = Calendar.getInstance(timeZone);
         this.adjusted.setTime(date);
         this.adjusted.set(14, 0);
         this.frequency = 1;
         this.frequencyUnit = 0;
      }

      public void revert(int unit) {
         this.adjusted.set(unit, this.original.get(unit));
      }
   }

   public static class TimeIncrementUnitEL {
      private TimeIncrementUnitEL() {
      }

      private static void adjustTimeUnit(int unit) {
         Integer currentUnit = (Integer)ELEval.getVariablesInScope().getContextVariable("timeUnit");
         if (currentUnit == null || currentUnit < unit) {
            ELEval.getVariablesInScope().addVariable("timeUnit", unit);
         }

      }

      @ElFunction(
         name = "YYYY"
      )
      public static int YYYY() {
         adjustTimeUnit(1);
         return 1;
      }

      @ElFunction(
         name = "YY"
      )
      public static int YY() {
         return YYYY();
      }

      @ElFunction(
         name = "MM"
      )
      public static int MM() {
         adjustTimeUnit(2);
         return 2;
      }

      @ElFunction(
         name = "DD"
      )
      public static int DD() {
         adjustTimeUnit(5);
         return 5;
      }

      @ElFunction(
         name = "hh"
      )
      public static int hh() {
         adjustTimeUnit(11);
         return 11;
      }

      @ElFunction(
         name = "mm"
      )
      public static int mm() {
         adjustTimeUnit(12);
         return 12;
      }

      @ElFunction(
         name = "ss"
      )
      public static int ss() {
         adjustTimeUnit(13);
         return 13;
      }

      @ElFunction(
         name = "every"
      )
      public static int every(@ElParam("value") int value, @ElParam("unit") int unit) {
         switch (unit) {
            case 1:
            case 2:
            case 5:
            case 11:
            case 12:
            case 13:
               ELEval.getVariablesInScope().getContextVariable("timeIncrement");
               return 0;
            case 3:
            case 4:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            default:
               throw new IllegalArgumentException(Utils.format("Invalid Calendar unit ordinal '{}'", new Object[]{unit}));
         }
      }
   }
}
