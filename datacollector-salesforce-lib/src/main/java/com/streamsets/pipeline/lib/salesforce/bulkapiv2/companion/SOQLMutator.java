package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SOQLMutator {
   private static final String SELECT = "select";
   private static final String FROM = "from";
   private static final String WHERE = "where";
   private static final String HAVING = "having";
   private static final String ORDER_BY = "order by";
   private static final String GROUP_BY = "group by";
   private static final String LIMIT = "limit";
   private static final String OFFSET = "offset";
   private static final String[] CLAUSE_TYPE_KEYWORDS = new String[]{"select", "from", "where", "having", "group by", "order by", "limit", "offset"};
   private String originalSoql;
   private Map clauses = new HashMap();
   private Map clausesWithoutSubqueries = new HashMap();

   public SOQLMutator(String soql) {
      this.originalSoql = soql;
      this.parseQuery();
   }

   private void parseQuery() {
      String matchingClauseType = null;
      String currentClauseType = null;
      SOQLTokenizer tokenizer = new SOQLTokenizer(this.originalSoql);
      Iterator var4 = tokenizer.tokenize().iterator();

      while(var4.hasNext()) {
         String token = (String)var4.next();
         System.out.println(token);
         String[] var6 = CLAUSE_TYPE_KEYWORDS;
         int var7 = var6.length;

         for(int var8 = 0; var8 < var7; ++var8) {
            String clauseType = var6[var8];
            if (token.toLowerCase(Locale.US).matches(clauseType)) {
               matchingClauseType = clauseType;
               break;
            }
         }

         if (matchingClauseType != null) {
            currentClauseType = matchingClauseType;
            this.clauses.put(matchingClauseType, "");
            this.clausesWithoutSubqueries.put(matchingClauseType, "");
            matchingClauseType = null;
         } else if (currentClauseType != null) {
            this.clauses.put(currentClauseType, (String)this.clauses.get(currentClauseType) + token);
            if (!token.startsWith("(")) {
               this.clausesWithoutSubqueries.put(currentClauseType, (String)this.clausesWithoutSubqueries.get(currentClauseType) + token);
            }
         }
      }

   }

   public SOQLMutator replaceSelectFields(String commaSeparatedFields) {
      this.clauses.put("select", commaSeparatedFields);
      return this;
   }

   public SOQLMutator addSelectFields(String commaSeparatedFields) {
      this.clauses.put("select", commaSeparatedFields + "," + this.trimmedClause("select"));
      return this;
   }

   public SOQLMutator addWherePredicates(String commaSeparatedPredicates) {
      if (this.clauses.containsKey("where")) {
         this.clauses.put("where", commaSeparatedPredicates + " and " + this.trimmedClause("where"));
      } else {
         this.clauses.put("where", commaSeparatedPredicates);
      }

      return this;
   }

   public SOQLMutator replaceOrderBy(String commaSeparatedFields) {
      this.clauses.put("order by", commaSeparatedFields);
      return this;
   }

   public boolean isOrderingBy(String commaSeparatedFields) {
      return this.clauses.containsKey("order by") && this.equalsIgnoringWhiteSpaces(commaSeparatedFields, (String)this.clauses.get("order by"));
   }

   public boolean hasOrderBy() {
      return this.clauses.containsKey("order by");
   }

   public boolean isSelectingField(String field) {
      List selectedFields = Arrays.asList(((String)this.clausesWithoutSubqueries.get("select")).split("[, ]+"));
      return selectedFields.contains(field);
   }

   public SOQLBuilder asBuilder() {
      return SOQLBuilder.getInstanceWithFields(this.trimmedClause("select")).from(this.trimmedClause("from")).where(this.trimmedClause("where")).having(this.trimmedClause("having")).groupBy(this.trimmedClause("group by")).orderBy(this.trimmedClause("order by")).limit(this.clauseAsInteger("limit")).offset(this.clauseAsInteger("offset"));
   }

   private boolean equalsIgnoringWhiteSpaces(String s1, String s2) {
      return this.removeWhiteSpaces(s1).equals(this.removeWhiteSpaces(s2));
   }

   private String removeWhiteSpaces(String s) {
      return s.replaceAll("[ ]*", "");
   }

   private String trimmedClause(String clauseType) {
      return this.clauses.containsKey(clauseType) ? ((String)this.clauses.get(clauseType)).trim() : "";
   }

   private Integer clauseAsInteger(String clauseType) {
      return this.clauses.containsKey(clauseType) ? new Integer(((String)this.clauses.get(clauseType)).trim()) : null;
   }

   public static class SOQLTokenizer {
      private String soql;
      private List tokens = new ArrayList();
      private boolean inWhiteSpace = false;
      private boolean inQuotes = false;
      private int depth = 0;
      private char lastCh = 0;
      private StringBuilder currentToken = new StringBuilder();

      public SOQLTokenizer(String soql) {
         this.soql = soql;
      }

      private void pushToken() {
         this.tokens.add(this.currentToken.toString());
         this.currentToken = new StringBuilder();
      }

      private void beginWhiteSpace() {
         if (this.depth == 0) {
            this.pushToken();
         }

         this.inWhiteSpace = true;
         this.currentToken.append(' ');
      }

      private void beginWord(char ch) {
         if (this.depth == 0) {
            this.pushToken();
         }

         this.inWhiteSpace = false;
         this.currentToken.append(ch);
      }

      private void beginParenthesized() {
         if (this.depth == 0) {
            this.pushToken();
         }

         this.inWhiteSpace = false;
         ++this.depth;
         this.currentToken.append('(');
      }

      private void endParenthesized() {
         this.currentToken.append(')');
         --this.depth;
         if (this.depth == 0) {
            this.pushToken();
         }

      }

      private void beginQuoted() {
         if (this.depth == 0) {
            this.pushToken();
         }

         this.inQuotes = true;
         this.inWhiteSpace = false;
         this.currentToken.append('\'');
      }

      private void endQuoted() {
         this.currentToken.append('\'');
         if (this.depth == 0) {
            this.pushToken();
         }

         this.inQuotes = false;
      }

      private List processTokens() {
         List processedTokens = new ArrayList();

         for(int i = 0; i < this.tokens.size(); ++i) {
            String token = (String)this.tokens.get(i);
            if (i + 2 < this.tokens.size()) {
               String nextToken = (String)this.tokens.get(i + 1);
               String afterNextToken = (String)this.tokens.get(i + 2);
               if (nextToken.trim().isEmpty() && afterNextToken.equalsIgnoreCase("by") && (token.equalsIgnoreCase("order") || token.equalsIgnoreCase("group"))) {
                  processedTokens.add(token + " " + afterNextToken);
                  i += 2;
                  continue;
               }
            }

            processedTokens.add(token);
         }

         return processedTokens;
      }

      public List tokenize() {
         char[] chars = this.soql.toCharArray();
         char[] var2 = chars;
         int var3 = chars.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            char ch = var2[var4];
            switch (ch) {
               case ' ':
                  if (!this.inWhiteSpace && !this.inQuotes && this.depth == 0) {
                     this.beginWhiteSpace();
                     break;
                  }

                  this.currentToken.append(ch);
                  break;
               case '!':
               case '"':
               case '#':
               case '$':
               case '%':
               case '&':
               default:
                  if (this.inWhiteSpace) {
                     this.beginWord(ch);
                  } else {
                     this.currentToken.append(ch);
                  }
                  break;
               case '\'':
                  if (!this.inQuotes) {
                     this.beginQuoted();
                  } else if (this.lastCh != '\\') {
                     this.endQuoted();
                  } else {
                     this.currentToken.append(ch);
                  }
                  break;
               case '(':
                  if (!this.inQuotes) {
                     this.beginParenthesized();
                  } else {
                     this.currentToken.append(ch);
                  }
                  break;
               case ')':
                  if (!this.inQuotes) {
                     this.endParenthesized();
                  } else {
                     this.currentToken.append(ch);
                  }
            }

            this.lastCh = ch;
         }

         if (this.currentToken.length() > 0) {
            this.tokens.add(this.currentToken.toString());
         }

         return this.processTokens();
      }
   }
}
