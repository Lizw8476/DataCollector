package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.shaded.org.apache.catalina.util.Strftime;
import java.util.Locale;

public class ApacheCustomLogHelper {
   private static final int PERCENT_STATE = 0;
   private static final int LITERAL_STATE = 1;
   private static final int NEXT_LAYOUT = 2;
   private static final int ERROR = -1;

   private ApacheCustomLogHelper() {
   }

   public static String translateApacheLayoutToGrok(String patternLayout) throws DataParserException {
      int state = 2;
      StringBuilder regex = new StringBuilder();
      StringBuilder partialRegex = new StringBuilder();
      String argument = null;

      for(int index = 0; index < patternLayout.length(); ++index) {
         char c = patternLayout.charAt(index);
         switch (c) {
            case ' ':
               regex.append(partialRegex.toString()).append(" ");
               partialRegex.setLength(0);
               break;
            case '!':
            case ',':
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
               if (state != 0) {
                  if (state != 2) {
                     throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
                  }

                  partialRegex.append(c);
               }
               break;
            case '"':
            case '#':
            case '$':
            case '&':
            case '\'':
            case '(':
            case ')':
            case '*':
            case '+':
            case '/':
            case ':':
            case ';':
            case '<':
            case '=':
            case '>':
            case '?':
            case '@':
            case 'E':
            case 'F':
            case 'G':
            case 'J':
            case 'K':
            case 'L':
            case 'M':
            case 'N':
            case 'Q':
            case 'S':
            case 'W':
            case 'Y':
            case 'Z':
            case '\\':
            case '^':
            case '_':
            case '`':
            case 'c':
            case 'd':
            case 'g':
            case 'j':
            default:
               if (state == 0) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               partialRegex.append(c);
               break;
            case '%':
               state = 0;
               ++index;
               StringBuilder sb = new StringBuilder();
               if (index < patternLayout.length()) {
                  if (patternLayout.charAt(index) == '{') {
                     ++index;

                     while(index < patternLayout.length() && patternLayout.charAt(index) != '}') {
                        sb.append(patternLayout.charAt(index++));
                     }

                     argument = sb.toString();
                  } else if (patternLayout.charAt(index) == '>' || patternLayout.charAt(index) == '<') {
                     sb.append(patternLayout.charAt(index));
                     argument = sb.toString();
                  }
               }

               if (argument == null) {
                  --index;
               }
               break;
            case '-':
               if (state == 0) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               if (state == 2) {
                  partialRegex.append(c);
               } else if (state == 1) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }
               break;
            case '.':
               if (state == 0) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               if (state != 2) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               partialRegex.append("\\.");
               break;
            case 'A':
               state = checkStateAndAppend(partialRegex, state, "%{IP:localIpAddress}", c);
               break;
            case 'B':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:bytesSent}", c);
               break;
            case 'C':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:cookieContent}", c);
               argument = null;
               break;
            case 'D':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:timeToServeMicroSecs}", c);
               break;
            case 'H':
               state = checkStateAndAppend(partialRegex, state, "HTTP/%{NUMBER:httpversion}", c);
               break;
            case 'I':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:bytesReceived}", c);
               break;
            case 'O':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:bytesSent}", c);
               break;
            case 'P':
               if (argument != null && !argument.equals("pid") && !argument.equals("tid") && !argument.equals("hextid")) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:childPid}", c);
               argument = null;
               break;
            case 'R':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:responseHandler}", c);
               break;
            case 'T':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:timeToServeRequest}", c);
               break;
            case 'U':
               state = checkStateAndAppend(partialRegex, state, "%{NOTSPACE:urlPath}", c);
               break;
            case 'V':
               state = checkStateAndAppend(partialRegex, state, "%{HOST:canonicalServerName}", c);
               break;
            case 'X':
               state = checkStateAndAppend(partialRegex, state, "%{WORD:connectionStatus}", c);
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
            case 'a':
               state = checkStateAndAppend(partialRegex, state, "%{IP:remoteIpAddress}", c);
               break;
            case 'b':
               state = checkStateAndAppend(partialRegex, state, "(?:%{NUMBER:bytesSent}|-)", c);
               break;
            case 'e':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:envContent}", c);
               argument = null;
               break;
            case 'f':
               state = checkStateAndAppend(partialRegex, state, "%{JAVAFILE:filename}", c);
               break;
            case 'h':
               state = checkStateAndAppend(partialRegex, state, "%{IPORHOST:remoteHost}", c);
               break;
            case 'i':
               if (argument != null && argument.equals("Referer")) {
                  state = checkStateAndAppend(partialRegex, state, "%{DATA:referer}", c);
               } else if (argument != null && argument.equals("User-agent")) {
                  state = checkStateAndAppend(partialRegex, state, "%{DATA:userAgent}", c);
               } else {
                  state = checkStateAndAppend(partialRegex, state, "%{DATA:headerContent}", c);
               }

               argument = null;
               break;
            case 'k':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:keepAlive}", c);
               break;
            case 'l':
               state = checkStateAndAppend(partialRegex, state, "%{USER:logName}", c);
               break;
            case 'm':
               state = checkStateAndAppend(partialRegex, state, "%{WORD:requestMethod}", c);
               break;
            case 'n':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:note}", c);
               argument = null;
               break;
            case 'o':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:contents}", c);
               argument = null;
               break;
            case 'p':
               if (argument != null && !argument.equals("canonical") && !argument.equals("local") && !argument.equals("remote")) {
                  throw new DataParserException(Errors.LOG_PARSER_02, new Object[]{patternLayout});
               }

               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:canonicalPort}", c);
               argument = null;
               break;
            case 'q':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:queryString}", c);
               break;
            case 'r':
               state = checkStateAndAppend(partialRegex, state, "%{DATA:request}", c);
               break;
            case 's':
               state = checkStateAndAppend(partialRegex, state, "%{NUMBER:status}", c);
               argument = null;
               break;
            case 't':
               state = checkStateAndAppend(partialRegex, state, getDatePatternFromArgument(argument), c);
               argument = null;
               break;
            case 'u':
               state = checkStateAndAppend(partialRegex, state, "%{USER:remoteUser}", c);
               break;
            case 'v':
               state = checkStateAndAppend(partialRegex, state, "%{HOST:canonicalServerName}", c);
         }
      }

      regex.append(partialRegex.toString());
      return "^" + regex.toString().trim();
   }

   private static String getArgument(String token, int index) {
      StringBuilder sb = new StringBuilder();
      if (index < token.length()) {
         if (token.charAt(index) == '{') {
            ++index;

            while(index < token.length() && token.charAt(index) != '}') {
               sb.append(token.charAt(index++));
            }

            return sb.toString();
         }

         if (token.charAt(index) == '>' || token.charAt(index) == '<') {
            sb.append(token.charAt(index));
            return sb.toString();
         }
      }

      return null;
   }

   public static String getDatePatternFromArgument(String dateArgument) {
      String datePattern;
      if (dateArgument != null && !dateArgument.isEmpty()) {
         Strftime strftime = new Strftime(dateArgument, Locale.getDefault());
         String simpleDateFormat = strftime.convertDateFormat(dateArgument);
         datePattern = Log4jHelper.getPatternFromDateArgument(simpleDateFormat);
      } else {
         datePattern = getDefaultDatePattern();
      }

      return "(?<requestTime>" + datePattern + ")";
   }

   public static String getDefaultDatePattern() {
      return "%{HTTPDATE}";
   }

   private static int checkStateAndAppend(StringBuilder sb, int state, String pattern, char c) {
      if (state == 0) {
         sb.append(pattern);
         state = 2;
      } else if (state == 2) {
         sb.append(c);
      } else {
         state = -1;
      }

      return state;
   }
}
