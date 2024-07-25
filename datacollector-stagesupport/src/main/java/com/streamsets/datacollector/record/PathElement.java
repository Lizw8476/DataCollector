package com.streamsets.datacollector.record;

import com.streamsets.datacollector.util.EscapeUtil;
import com.streamsets.pipeline.api.InvalidFieldPathException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.FieldPathExpressionUtil;
import java.util.ArrayList;
import java.util.List;

public class PathElement {
   private final Type type;
   private final String name;
   private final int idx;
   public static final String WILDCARD_ANY_LENGTH = "*";
   public static final String WILDCARD_SINGLE_CHAR = "?";
   public static final int WILDCARD_INDEX_ANY_LENGTH = -1;
   public static final int WILDCARD_INDEX_SINGLE_CHAR = -2;
   public static final PathElement ROOT;
   public static final String INVALID_FIELD_PATH = "Invalid fieldPath '{}' at char '{}'";
   public static final String INVALID_FIELD_PATH_REASON = "Invalid fieldPath '{}' at char '{}' ({})";
   public static final String REASON_EMPTY_FIELD_NAME = "field name can't be empty";
   public static final String REASON_INVALID_START = "field path needs to start with '[' or '/'";
   public static final String REASON_NOT_VALID_EXPR = "only numbers, the '*' character, or a field path EL expression is allowed between '[' and ']'";
   public static final String REASON_QUOTES = "quotes are not properly closed";
   public static final String INVALID_FIELD_PATH_NUMBER = "Invalid fieldPath '{}' at char '{}' ('{}' needs to be a number, the '*' character, or a field path EL expression)";

   private PathElement(Type type, String name, int idx) {
      this.type = type;
      this.name = name;
      this.idx = idx;
   }

   public static PathElement createMapElement(String name) {
      return new PathElement(PathElement.Type.MAP, name, 0);
   }

   public static PathElement createArrayElement(int idx) {
      return new PathElement(PathElement.Type.LIST, null, idx);
   }

   public static PathElement createFieldExpressionElement(String expression) {
      return new PathElement(PathElement.Type.FIELD_EXPRESSION, expression, 0);
   }

   public Type getType() {
      return this.type;
   }

   public String getName() {
      return this.name;
   }

   public int getIndex() {
      return this.idx;
   }

   public String toString() {
      switch (this.type) {
         case ROOT:
            return "PathElement[type=ROOT]";
         case MAP:
            return Utils.format("PathElement[type=MAP, name='{}']", new Object[]{this.getName()});
         case LIST:
            return Utils.format("PathElement[type=LIST, idx='{}']", new Object[]{this.getIndex()});
         case FIELD_EXPRESSION:
            return Utils.format("PathElement[type=FIELD_EXPRESSION, expression='{}']", new Object[]{this.getName()});
         default:
            throw new IllegalStateException();
      }
   }

   public static List parse(String fieldPath, boolean isSingleQuoteEscaped) {
      return parse(fieldPath, isSingleQuoteEscaped, false);
   }

   public static List parse(String fieldPath, boolean isSingleQuoteEscaped, boolean includeFieldPathExpressionElements) {
      if (fieldPath == null) {
         throw new NullPointerException("fieldPath cannot be null");
      } else {
         fieldPath = EscapeUtil.standardizePathForParse(fieldPath, isSingleQuoteEscaped);
         List elements = new ArrayList();
         elements.add(ROOT);
         if (!fieldPath.isEmpty()) {
            char[] chars = fieldPath.toCharArray();
            boolean requiresStart = true;
            boolean requiresName = false;
            int squareBracketsDepth = 0;
            boolean singleQuote = false;
            boolean doubleQuote = false;
            StringBuilder collector = new StringBuilder();
            int pos = 0;

            while(true) {
               if (pos >= chars.length) {
                  if (!singleQuote && !doubleQuote) {
                     if (pos < chars.length) {
                        throw new InvalidFieldPathException(Utils.format("Invalid fieldPath '{}' at char '{}'", new Object[]{fieldPath, pos}));
                     }

                     if (collector.length() > 0) {
                        elements.add(createMapElement(collector.toString()));
                     }
                     break;
                  }

                  throw new InvalidFieldPathException(Utils.format("Invalid fieldPath '{}' at char '{}' ({})", new Object[]{fieldPath, 0, "quotes are not properly closed"}));
               }

               char ch = chars[pos];
               if (requiresStart && squareBracketsDepth == 0) {
                  requiresStart = false;
                  requiresName = false;
                  singleQuote = false;
                  doubleQuote = false;
                  switch (ch) {
                     case '/':
                        requiresName = true;
                        break;
                     case '[':
                        ++squareBracketsDepth;
                        break;
                     default:
                        throw new InvalidFieldPathException(Utils.format("Invalid fieldPath '{}' at char '{}' ({})", new Object[]{fieldPath, 0, "field path needs to start with '[' or '/'"}));
                  }
               } else if (requiresName) {
                  switch (ch) {
                     case '"':
                        if (pos != 0 && chars[pos - 1] == '\\') {
                           collector.setLength(collector.length() - 1);
                           collector.append(ch);
                        } else if (!singleQuote) {
                           doubleQuote = !doubleQuote;
                        } else {
                           collector.append(ch);
                        }
                        break;
                     case '\'':
                        if (pos != 0 && chars[pos - 1] == '\\') {
                           collector.setLength(collector.length() - 1);
                           collector.append(ch);
                        } else if (!doubleQuote) {
                           singleQuote = !singleQuote;
                        } else {
                           collector.append(ch);
                        }
                        break;
                     case '/':
                     case '[':
                     case ']':
                        if (!singleQuote && !doubleQuote) {
                           requiresName = false;
                           if (ch == '[') {
                              if (squareBracketsDepth++ > 0) {
                                 collector.append(ch);
                              }
                           } else if (ch == ']') {
                              --squareBracketsDepth;
                              if (squareBracketsDepth > 0) {
                                 collector.append(ch);
                              }
                           }

                           if (chars.length <= pos + 1) {
                              throw new InvalidFieldPathException(Utils.format("Invalid fieldPath '{}' at char '{}' ({})", new Object[]{fieldPath, pos, "field name can't be empty"}));
                           }

                           if (ch == chars[pos + 1]) {
                              collector.append(ch);
                              ++pos;
                           } else {
                              elements.add(createMapElement(collector.toString()));
                              requiresStart = true;
                              squareBracketsDepth = 0;
                              collector.setLength(0);
                              --pos;
                           }
                        } else {
                           collector.append(ch);
                        }
                        break;
                     default:
                        collector.append(ch);
                  }
               } else if (squareBracketsDepth > 0) {
                  switch (ch) {
                     case '*':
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
                        collector.append(ch);
                        break;
                     case '[':
                        ++squareBracketsDepth;
                     case '+':
                     case ',':
                     case '-':
                     case '.':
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
                     case 'C':
                     case 'D':
                     case 'E':
                     case 'F':
                     case 'G':
                     case 'H':
                     case 'I':
                     case 'J':
                     case 'K':
                     case 'L':
                     case 'M':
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
                     case 'X':
                     case 'Y':
                     case 'Z':
                     case '\\':
                     default:
                        collector.append(ch);
                        break;
                     case ']':
                        --squareBracketsDepth;
                        if (squareBracketsDepth == 0) {
                           String bracketedString = collector.toString();
                           if (FieldPathExpressionUtil.isFieldPathExpression(bracketedString)) {
                              if (includeFieldPathExpressionElements) {
                                 elements.add(createFieldExpressionElement(bracketedString));
                              }

                              requiresStart = true;
                              squareBracketsDepth = 0;
                              collector.setLength(0);
                           } else {
                              boolean singleCharWildcard = "?".equals(bracketedString);
                              boolean wildcardAnyLength = "*".equals(bracketedString);
                              boolean wildcardIndex = singleCharWildcard || wildcardAnyLength;
                              if (!wildcardIndex && !bracketedString.matches("[0-9]+")) {
                                 throw new InvalidFieldPathException(Utils.format("Invalid fieldPath '{}' at char '{}' ({})", new Object[]{fieldPath, pos, "only numbers, the '*' character, or a field path EL expression is allowed between '[' and ']'"}));
                              }

                              try {
                                 int index = singleCharWildcard ? -2 : -1;
                                 if (!wildcardIndex) {
                                    index = Integer.parseInt(bracketedString);
                                 }

                                 elements.add(createArrayElement(index));
                                 requiresStart = true;
                                 squareBracketsDepth = 0;
                                 collector.setLength(0);
                              } catch (NumberFormatException var18) {
                                 throw new InvalidFieldPathException(Utils.format("Invalid fieldPath '{}' at char '{}' ('{}' needs to be a number, the '*' character, or a field path EL expression)", new Object[]{fieldPath, pos, bracketedString}), var18);
                              }
                           }
                        } else {
                           collector.append(ch);
                        }
                  }
               }

               ++pos;
            }
         }

         return elements;
      }
   }

   static {
      ROOT = new PathElement(PathElement.Type.ROOT, null, 0);
   }

   public static enum Type {
      ROOT,
      MAP,
      LIST,
      FIELD_EXPRESSION;

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{ROOT, MAP, LIST, FIELD_EXPRESSION};
      }
   }
}
