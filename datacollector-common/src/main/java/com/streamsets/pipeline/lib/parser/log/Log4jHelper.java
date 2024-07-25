package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.lib.parser.DataParserException;

public class Log4jHelper {
   private static final int PERCENT_STATE = 0;
   private static final int LITERAL_STATE = 1;
   private static final int NEXT_LAYOUT = 2;
   private static final int ERROR = -1;
   private static final String TRAILING_SPACE = "(?:\\s*)";

   private Log4jHelper() {
   }

   public static String translateLog4jLayoutToGrok(String patternLayout) throws DataParserException {
      while(patternLayout.endsWith("%n")) {
         patternLayout = patternLayout.substring(0, patternLayout.length() - 2);
      }

      int state = 2;
      StringBuilder regex = new StringBuilder();
      StringBuilder partialRegex = new StringBuilder();
      int index = 0;
      boolean leftPadWithSpace = false;

      for(boolean rightPadWithSpace = false; index < patternLayout.length(); ++index) {
         char c = patternLayout.charAt(index);
         String argument;
         switch (c) {
            case ' ':
               regex.append(partialRegex.toString()).append(" ");
               partialRegex.setLength(0);
               leftPadWithSpace = false;
               rightPadWithSpace = false;
               break;
            case '!':
            case '"':
            case '#':
            case '$':
            case '&':
            case '\'':
            case '(':
            case ')':
            case '*':
            case '+':
            case ',':
            case '/':
            case ':':
            case ';':
            case '<':
            case '=':
            case '>':
            case '?':
            case '@':
            case 'A':
            case 'B':
            case 'D':
            case 'E':
            case 'G':
            case 'H':
            case 'I':
            case 'J':
            case 'K':
            case 'N':
            case 'O':
            case 'P':
            case 'Q':
            case 'R':
            case 'S':
            case 'T':
            case 'U':
            case 'V':
            case 'W':
            case 'Y':
            case 'Z':
            case '\\':
            case '^':
            case '_':
            case '`':
            case 'a':
            case 'b':
            case 'e':
            case 'f':
            case 'g':
            case 'h':
            case 'i':
            case 'j':
            case 'k':
            case 'o':
            case 'q':
            case 's':
            case 'u':
            case 'v':
            case 'w':
            default:
               if (state == 0) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               partialRegex.append(c);
               break;
            case '%':
               state = 0;
               break;
            case '-':
               if (state == 0) {
                  rightPadWithSpace = true;
               } else if (state == 2) {
                  partialRegex.append(c);
               } else if (state == 1) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }
               break;
            case '.':
               if (state != 0) {
                  if (state != 2) {
                     throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
                  }

                  partialRegex.append("\\.");
               }
               break;
            case '0':
            case '1':
            case '2':
            case '3':
            case '4':
            case '5':
            case '6':
            case '7':
            case '8':
            case '9':
               if (state == 0) {
                  if (!rightPadWithSpace && !leftPadWithSpace) {
                     partialRegex.append("(?:\\s*)");
                     leftPadWithSpace = true;
                  }
               } else {
                  if (state != 2) {
                     throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
                  }

                  partialRegex.append(c);
               }
               break;
            case 'C':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{JAVACLASS:class}", c, rightPadWithSpace);
               break;
            case 'F':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{JAVAFILE:filename}", c, rightPadWithSpace);
               break;
            case 'L':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{NONNEGINT:line}", c, rightPadWithSpace);
               break;
            case 'M':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{WORD:method}", c, rightPadWithSpace);
               break;
            case 'X':
               ++index;
               argument = getArgument(patternLayout, index);
               if (null == argument) {
                  state = checkStateAndAppend(partialRegex, state, getDefaultMDCPattern(), c, rightPadWithSpace);
               } else {
                  index += argument.length() + 1;
                  state = checkStateAndAppend(partialRegex, state, "%{DATA:" + argument + "}?", c, rightPadWithSpace);
               }
               break;
            case '[':
            case ']':
               if (state == 0) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               if (state == 2) {
                  partialRegex.append("\\").append(c);
               } else if (state == 1) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }
               break;
            case 'c':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{JAVACLASS:category}", c, rightPadWithSpace);
               break;
            case 'd':
               ++index;
               argument = getArgument(patternLayout, index);
               if (argument != null) {
                  index += argument.length() + 1;
               } else {
                  --index;
               }

               state = checkStateAndAppend(partialRegex, state, getDatePatternFromArgument(argument), c, rightPadWithSpace);
               break;
            case 'l':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{JAVASTACKTRACEPART:location}", c, rightPadWithSpace);
               break;
            case 'm':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{GREEDYDATA:message}", c, rightPadWithSpace);
               break;
            case 'n':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "\\r?\\n", c, rightPadWithSpace);
               break;
            case 'p':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{LOGLEVEL:severity}", c, rightPadWithSpace);
               break;
            case 'r':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{INT:relativetime}", c, rightPadWithSpace);
               break;
            case 't':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{DATA:thread}", c, rightPadWithSpace);
               break;
            case 'x':
               index += ignoreArgument(patternLayout, index);
               state = checkStateAndAppend(partialRegex, state, "%{DATA:ndc}?", c, rightPadWithSpace);
         }
      }

      regex.append(partialRegex.toString());
      return "^" + regex.toString().trim();
   }

   private static int ignoreArgument(String token, int index) {
      ++index;
      String argument = getArgument(token, index);
      return argument != null ? argument.length() + 2 : 0;
   }

   private static String getArgument(String token, int index) {
      if (index < token.length() && token.charAt(index) == '{') {
         ++index;
         StringBuilder sb = new StringBuilder();

         while(index < token.length() && token.charAt(index) != '}') {
            sb.append(token.charAt(index++));
         }

         return sb.toString();
      } else {
         return null;
      }
   }

   public static String getDatePatternFromArgument(String dateArgument) {
      String datePattern;
      if (dateArgument != null && !dateArgument.isEmpty()) {
         switch (dateArgument) {
            case "DEFAULT":
            case "ISO8601":
               datePattern = "%{TIMESTAMP_ISO8601}";
               break;
            case "ABSOLUTE":
               datePattern = "%{HOUR}:%{MINUTE}:%{SECOND}";
               break;
            case "DATE":
               datePattern = "%{MONTHDAY} %{MONTH} %{YEAR} %{HOUR}:%{MINUTE}:%{SECOND}";
               break;
            default:
               datePattern = getPatternFromDateArgument(dateArgument);
         }
      } else {
         datePattern = getDefaultDatePattern();
      }

      return "(?<timestamp>" + datePattern + ")";
   }

   private static String getDefaultMDCPattern() {
      return "\\{(?<mdc>(?:\\{[^\\}]*,[^\\}]*\\})*)\\}";
   }

   public static String getDefaultDatePattern() {
      return "%{TIMESTAMP_ISO8601}";
   }

   public static String getPatternFromDateArgument(String dateFormat) {
      return ".{" + dateFormat.length() + "}";
   }

   private static int checkStateAndAppend(StringBuilder sb, int state, String pattern, char c, boolean rightPadWithSpace) {
      if (state == 0) {
         sb.append(pattern);
         if (rightPadWithSpace) {
            sb.append("(?:\\s*)");
         }

         state = 2;
      } else if (state == 2) {
         sb.append(c);
      } else {
         state = -1;
      }

      return state;
   }
}
