package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.impl.Utils;

public class MathEL {
   private static Operation ABS = new Operation("abs") {
      protected Object calculate(GivenType type, Object param, Object secondParam) {
         switch (type) {
            case DOUBLE:
               return Math.abs((Double)param);
            case FLOAT:
               return Math.abs((Float)param);
            case INT:
               return Math.abs((Integer)param);
            case LONG:
               return Math.abs((Long)param);
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
         }
      }
   };
   private static Operation CEIL = new Operation("ceil") {
      protected Object calculate(GivenType type, Object param, Object secondParam) {
         switch (type) {
            case DOUBLE:
            case FLOAT:
               return Math.ceil((Double)param);
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
         }
      }
   };
   private static Operation FLOOR = new Operation("floor") {
      protected Object calculate(GivenType type, Object param, Object secondParam) {
         switch (type) {
            case DOUBLE:
            case FLOAT:
               return Math.floor((Double)param);
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
         }
      }
   };
   private static Operation MAX = new Operation("max") {
      protected Object calculate(GivenType type, Object param, Object secondParam) {
         switch (type) {
            case DOUBLE:
               return Math.max((Double)param, (Double)secondParam);
            case FLOAT:
               return Math.max((double)(Float)param, (Double)secondParam);
            case INT:
               return Math.max((Integer)param, (Integer)secondParam);
            case LONG:
               return Math.max((Long)param, (Long)secondParam);
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
         }
      }
   };
   private static Operation MIN = new Operation("min") {
      protected Object calculate(GivenType type, Object param, Object secondParam) {
         switch (type) {
            case DOUBLE:
               return Math.min((Double)param, (Double)secondParam);
            case FLOAT:
               return Math.min((double)(Float)param, (Double)secondParam);
            case INT:
               return Math.min((Integer)param, (Integer)secondParam);
            case LONG:
               return Math.min((Long)param, (Long)secondParam);
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
         }
      }
   };
   private static Operation ROUND = new Operation("round") {
      protected Object calculate(GivenType type, Object param, Object secondParam) {
         switch (type) {
            case DOUBLE:
               return Math.round((Double)param);
            case FLOAT:
               return Math.round((Float)param);
            default:
               throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
         }
      }
   };

   private static Object convertStringToAppropriateNumber(String value) {
      if(value.contains(".")) {
         return Double.valueOf(value);
      } else {
         return Long.valueOf(value);
      }
   }

   @ElFunction(
      prefix = "math",
      name = "abs",
      description = "Returns absolute value of the argument."
   )
   public static Object abs(@ElParam("number") Object number) {
      return ABS.process(number);
   }

   @ElFunction(
      prefix = "math",
      name = "ceil",
      description = "Returns the smallest (closest to negative infinity) double value that is greater than or equal to the argument and is equal to a mathematical integer."
   )
   public static Object ceil(@ElParam("number") Object number) {
      return CEIL.process(number);
   }

   @ElFunction(
      prefix = "math",
      name = "floor",
      description = "Returns the largest (closest to positive infinity) double value that is less than or equal to the argument and is equal to a mathematical integer."
   )
   public static Object floor(@ElParam("number") Object number) {
      return FLOOR.process(number);
   }

   @ElFunction(
      prefix = "math",
      name = "max",
      description = "Returns the greater of two numbers."
   )
   public static Object max(@ElParam("Number 1") Object number, @ElParam("Number 2") Object number2) {
      return MAX.process(number, number2);
   }

   @ElFunction(
      prefix = "math",
      name = "min",
      description = "Return minimal value of given two numbers."
   )
   public static Object min(@ElParam("Number 1") Object number, @ElParam("Number 2") Object number2) {
      return MIN.process(number, number2);
   }

   @ElFunction(
      prefix = "math",
      name = "round",
      description = "Returns the closest int or long to the argument, with ties rounding up."
   )
   public static Object round(@ElParam("number") Object number) {
      return ROUND.process(number);
   }

   private MathEL() {
   }

   private abstract static class Operation {
      String operationName;

      public Operation(String name) {
         this.operationName = name;
      }

      public Object process(Object... params) {
         if (params != null && params.length >= 1 && params.length <= 2) {
            Object param = params[0];
            if (param == null) {
               return null;
            } else {
               if (param instanceof String) {
                  param = MathEL.convertStringToAppropriateNumber((String)param);
               }

               Object secondParam = null;
               if (params.length > 1) {
                  secondParam = params[1];
                  if (secondParam == null) {
                     return null;
                  }

                  if (secondParam instanceof String) {
                     secondParam = MathEL.convertStringToAppropriateNumber((String)secondParam);
                  }

                  if (param.getClass() != secondParam.getClass()) {
                     throw new IllegalArgumentException(Utils.format("Arguments for operation {} doesn't have the same type.", new Object[]{this.operationName}));
                  }
               }

               GivenType type;
               if (param.getClass() == Double.class) {
                  type = MathEL.GivenType.DOUBLE;
               } else if (param.getClass() == Float.class) {
                  type = MathEL.GivenType.FLOAT;
               } else if (param.getClass() == Integer.class) {
                  type = MathEL.GivenType.INT;
               } else {
                  if (param.getClass() != Long.class) {
                     throw new IllegalArgumentException(Utils.format("Unsupported data type {} for operation {} and value '{}'", new Object[]{param.getClass(), this.operationName, param}));
                  }

                  type = MathEL.GivenType.LONG;
               }

               return this.calculate(type, param, secondParam);
            }
         } else {
            throw new IllegalArgumentException(Utils.format("Invalid number of arguments for {}", new Object[]{this.operationName}));
         }
      }

      protected abstract Object calculate(GivenType var1, Object var2, Object var3);
   }

   static enum GivenType {
      DOUBLE,
      FLOAT,
      INT,
      LONG;

      // $FF: synthetic method
      private static GivenType[] $values() {
         return new GivenType[]{DOUBLE, FLOAT, INT, LONG};
      }
   }
}
