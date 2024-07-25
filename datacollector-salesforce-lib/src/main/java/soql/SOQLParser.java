package soql;

import java.util.List;
import org.antlr.v4.runtime.NoViableAltException;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.RuntimeMetaData;
import org.antlr.v4.runtime.TokenStream;
import org.antlr.v4.runtime.Vocabulary;
import org.antlr.v4.runtime.VocabularyImpl;
import org.antlr.v4.runtime.atn.ATN;
import org.antlr.v4.runtime.atn.ATNDeserializer;
import org.antlr.v4.runtime.atn.ParserATNSimulator;
import org.antlr.v4.runtime.atn.PredictionContextCache;
import org.antlr.v4.runtime.dfa.DFA;
import org.antlr.v4.runtime.tree.ParseTreeListener;
import org.antlr.v4.runtime.tree.TerminalNode;

public class SOQLParser extends Parser {
   protected static final DFA[] _decisionToDFA;
   protected static final PredictionContextCache _sharedContextCache;
   public static final int T__0 = 1;
   public static final int T__1 = 2;
   public static final int T__2 = 3;
   public static final int T__3 = 4;
   public static final int T__4 = 5;
   public static final int T__5 = 6;
   public static final int T__6 = 7;
   public static final int T__7 = 8;
   public static final int T__8 = 9;
   public static final int T__9 = 10;
   public static final int T__10 = 11;
   public static final int T__11 = 12;
   public static final int WHITESPACE = 13;
   public static final int SELECT = 14;
   public static final int TYPEOF = 15;
   public static final int FROM = 16;
   public static final int WHEN = 17;
   public static final int THEN = 18;
   public static final int ELSE = 19;
   public static final int END = 20;
   public static final int USING = 21;
   public static final int SCOPE = 22;
   public static final int WHERE = 23;
   public static final int LIKE = 24;
   public static final int IN = 25;
   public static final int NOT = 26;
   public static final int INCLUDES = 27;
   public static final int EXCLUDES = 28;
   public static final int NULL = 29;
   public static final int AND = 30;
   public static final int OR = 31;
   public static final int AT = 32;
   public static final int ABOVE = 33;
   public static final int BELOW = 34;
   public static final int ABOVE_OR_BELOW = 35;
   public static final int WITH = 36;
   public static final int DATA = 37;
   public static final int CATEGORY = 38;
   public static final int GROUP = 39;
   public static final int BY = 40;
   public static final int ROLLUP = 41;
   public static final int CUBE = 42;
   public static final int HAVING = 43;
   public static final int ORDER = 44;
   public static final int ASC = 45;
   public static final int DESC = 46;
   public static final int NULLS = 47;
   public static final int FIRST = 48;
   public static final int LAST = 49;
   public static final int LIMIT = 50;
   public static final int OFFSET = 51;
   public static final int FOR = 52;
   public static final int VIEW = 53;
   public static final int REFERENCE = 54;
   public static final int UPDATE = 55;
   public static final int TRACKING = 56;
   public static final int VIEWSTAT = 57;
   public static final int TRUE = 58;
   public static final int FALSE = 59;
   public static final int REAL = 60;
   public static final int INTEGER = 61;
   public static final int DATE_LITERAL = 62;
   public static final int DATE = 63;
   public static final int DATE_TIME = 64;
   public static final int YESTERDAY = 65;
   public static final int TODAY = 66;
   public static final int TOMORROW = 67;
   public static final int LAST_WEEK = 68;
   public static final int THIS_WEEK = 69;
   public static final int NEXT_WEEK = 70;
   public static final int LAST_MONTH = 71;
   public static final int THIS_MONTH = 72;
   public static final int NEXT_MONTH = 73;
   public static final int LAST_90_DAYS = 74;
   public static final int NEXT_90_DAYS = 75;
   public static final int LAST_N_DAYS_N = 76;
   public static final int NEXT_N_DAYS_N = 77;
   public static final int NEXT_N_WEEKS_N = 78;
   public static final int LAST_N_WEEKS_N = 79;
   public static final int NEXT_N_MONTHS_N = 80;
   public static final int LAST_N_MONTHS_N = 81;
   public static final int THIS_QUARTER = 82;
   public static final int LAST_QUARTER = 83;
   public static final int NEXT_QUARTER = 84;
   public static final int NEXT_N_QUARTERS_N = 85;
   public static final int LAST_N_QUARTERS_N = 86;
   public static final int THIS_YEAR = 87;
   public static final int LAST_YEAR = 88;
   public static final int NEXT_YEAR = 89;
   public static final int NEXT_N_YEARS_N = 90;
   public static final int LAST_N_YEARS_N = 91;
   public static final int THIS_FISCAL_QUARTER = 92;
   public static final int LAST_FISCAL_QUARTER = 93;
   public static final int NEXT_FISCAL_QUARTER = 94;
   public static final int NEXT_N_FISCAL_QUARTERS_N = 95;
   public static final int LAST_N_FISCAL_QUARTERS_N = 96;
   public static final int THIS_FISCAL_YEAR = 97;
   public static final int LAST_FISCAL_YEAR = 98;
   public static final int NEXT_FISCAL_YEAR = 99;
   public static final int NEXT_N_FISCAL_YEARS_N = 100;
   public static final int LAST_N_FISCAL_YEARS_N = 101;
   public static final int ESCAPED_QUOTE = 102;
   public static final int STRING = 103;
   public static final int EL = 104;
   public static final int IDENTIFIER = 105;
   public static final int RULE_keyword = 0;
   public static final int RULE_id_or_keyword = 1;
   public static final int RULE_statement = 2;
   public static final int RULE_fieldList = 3;
   public static final int RULE_fieldElement = 4;
   public static final int RULE_subquery = 5;
   public static final int RULE_fieldName = 6;
   public static final int RULE_field = 7;
   public static final int RULE_functionCall = 8;
   public static final int RULE_alias = 9;
   public static final int RULE_functionName = 10;
   public static final int RULE_function = 11;
   public static final int RULE_typeOfClause = 12;
   public static final int RULE_typeOfField = 13;
   public static final int RULE_whenThenClause = 14;
   public static final int RULE_whenFieldList = 15;
   public static final int RULE_whenObjectType = 16;
   public static final int RULE_elseClause = 17;
   public static final int RULE_objectList = 18;
   public static final int RULE_objectType = 19;
   public static final int RULE_filterScope = 20;
   public static final int RULE_conditionExpressions = 21;
   public static final int RULE_conditionExpression = 22;
   public static final int RULE_fieldExpression = 23;
   public static final int RULE_logicalOperator = 24;
   public static final int RULE_comparisonOperator = 25;
   public static final int RULE_value = 26;
   public static final int RULE_set = 27;
   public static final int RULE_filteringExpression = 28;
   public static final int RULE_dataCategorySelection = 29;
   public static final int RULE_dataCategoryGroupName = 30;
   public static final int RULE_filteringSelector = 31;
   public static final int RULE_dataCategoryName = 32;
   public static final int RULE_dataCategoryList = 33;
   public static final int RULE_fieldGroupByList = 34;
   public static final int RULE_fieldSubtotalGroupByList = 35;
   public static final int RULE_havingConditionExpression = 36;
   public static final int RULE_fieldOrderByList = 37;
   public static final int RULE_fieldOrderByElement = 38;
   public static final int RULE_numberOfRowsToReturn = 39;
   public static final int RULE_numberOfRowsToSkip = 40;
   public static final int RULE_forClause = 41;
   public static final int RULE_forElement = 42;
   public static final int RULE_updateClause = 43;
   public static final int RULE_updateElement = 44;
   public static final String[] ruleNames;
   private static final String[] _LITERAL_NAMES;
   private static final String[] _SYMBOLIC_NAMES;
   public static final Vocabulary VOCABULARY;
   /** @deprecated */
   @Deprecated
   public static final String[] tokenNames;
   public static final String _serializedATN = "\u0003悋Ꜫ脳맭䅼㯧瞆奤\u0003kƱ\u0004\u0002\t\u0002\u0004\u0003\t\u0003\u0004\u0004\t\u0004\u0004\u0005\t\u0005\u0004\u0006\t\u0006\u0004\u0007\t\u0007\u0004\b\t\b\u0004\t\t\t\u0004\n\t\n\u0004\u000b\t\u000b\u0004\f\t\f\u0004\r\t\r\u0004\u000e\t\u000e\u0004\u000f\t\u000f\u0004\u0010\t\u0010\u0004\u0011\t\u0011\u0004\u0012\t\u0012\u0004\u0013\t\u0013\u0004\u0014\t\u0014\u0004\u0015\t\u0015\u0004\u0016\t\u0016\u0004\u0017\t\u0017\u0004\u0018\t\u0018\u0004\u0019\t\u0019\u0004\u001a\t\u001a\u0004\u001b\t\u001b\u0004\u001c\t\u001c\u0004\u001d\t\u001d\u0004\u001e\t\u001e\u0004\u001f\t\u001f\u0004 \t \u0004!\t!\u0004\"\t\"\u0004#\t#\u0004$\t$\u0004%\t%\u0004&\t&\u0004'\t'\u0004(\t(\u0004)\t)\u0004*\t*\u0004+\t+\u0004,\t,\u0004-\t-\u0004.\t.\u0003\u0002\u0003\u0002\u0003\u0003\u0003\u0003\u0005\u0003a\n\u0003\u0003\u0004\u0003\u0004\u0006\u0004e\n\u0004\r\u0004\u000e\u0004f\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004n\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004r\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004y\n\u0004\u0005\u0004{\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u008a\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u008e\n\u0004\u0005\u0004\u0090\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u0095\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u0099\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u009d\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004¡\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004¥\n\u0004\u0003\u0004\u0003\u0004\u0003\u0005\u0003\u0005\u0003\u0005\u0003\u0005\u0007\u0005\u00ad\n\u0005\f\u0005\u000e\u0005°\u000b\u0005\u0005\u0005²\n\u0005\u0003\u0006\u0003\u0006\u0003\u0006\u0003\u0006\u0005\u0006¸\n\u0006\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0005\u0007Á\n\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0005\u0007Æ\n\u0007\u0003\u0007\u0003\u0007\u0005\u0007Ê\n\u0007\u0003\u0007\u0003\u0007\u0005\u0007Î\n\u0007\u0003\u0007\u0003\u0007\u0003\b\u0003\b\u0005\bÔ\n\b\u0003\t\u0003\t\u0003\t\u0007\tÙ\n\t\f\t\u000e\tÜ\u000b\t\u0003\n\u0003\n\u0005\nà\n\n\u0003\u000b\u0003\u000b\u0003\f\u0003\f\u0003\r\u0003\r\u0003\r\u0005\ré\n\r\u0003\r\u0003\r\u0003\u000e\u0003\u000e\u0003\u000e\u0006\u000eð\n\u000e\r\u000e\u000e\u000eñ\u0003\u000e\u0005\u000eõ\n\u000e\u0003\u000e\u0003\u000e\u0003\u000f\u0003\u000f\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0011\u0003\u0011\u0003\u0011\u0007\u0011ă\n\u0011\f\u0011\u000e\u0011Ć\u000b\u0011\u0003\u0012\u0003\u0012\u0003\u0013\u0003\u0013\u0003\u0013\u0003\u0014\u0003\u0014\u0003\u0014\u0007\u0014Đ\n\u0014\f\u0014\u000e\u0014ē\u000b\u0014\u0003\u0015\u0003\u0015\u0003\u0015\u0007\u0015Ę\n\u0015\f\u0015\u000e\u0015ě\u000b\u0015\u0003\u0016\u0003\u0016\u0003\u0017\u0003\u0017\u0003\u0017\u0003\u0017\u0007\u0017ģ\n\u0017\f\u0017\u000e\u0017Ħ\u000b\u0017\u0003\u0018\u0003\u0018\u0003\u0018\u0003\u0018\u0003\u0018\u0005\u0018ĭ\n\u0018\u0003\u0019\u0003\u0019\u0003\u0019\u0003\u0019\u0003\u001a\u0003\u001a\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0005\u001bł\n\u001b\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0005\u001cŏ\n\u001c\u0003\u001d\u0003\u001d\u0003\u001d\u0003\u001d\u0007\u001dŕ\n\u001d\f\u001d\u000e\u001dŘ\u000b\u001d\u0003\u001d\u0003\u001d\u0003\u001e\u0003\u001e\u0003\u001e\u0007\u001eş\n\u001e\f\u001e\u000e\u001eŢ\u000b\u001e\u0003\u001f\u0003\u001f\u0003\u001f\u0003\u001f\u0003 \u0003 \u0003!\u0003!\u0003\"\u0003\"\u0005\"Ů\n\"\u0003#\u0003#\u0003#\u0003#\u0003#\u0003#\u0003#\u0003$\u0003$\u0003$\u0007$ź\n$\f$\u000e$Ž\u000b$\u0003%\u0003%\u0003%\u0007%Ƃ\n%\f%\u000e%ƅ\u000b%\u0003&\u0003&\u0003'\u0003'\u0003'\u0007'ƌ\n'\f'\u000e'Ə\u000b'\u0003(\u0003(\u0005(Ɠ\n(\u0003(\u0003(\u0005(Ɨ\n(\u0003)\u0003)\u0003*\u0003*\u0003+\u0003+\u0003+\u0007+Ơ\n+\f+\u000e+ƣ\u000b+\u0003,\u0003,\u0003-\u0003-\u0003-\u0007-ƪ\n-\f-\u000e-ƭ\u000b-\u0003.\u0003.\u0003.\u0002\u0002/\u0002\u0004\u0006\b\n\f\u000e\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e \"$&(*,.02468:<>@BDFHJLNPRTVXZ\u0002\t\u0004\u0002))..\u0004\u0002\u001c\u001c !\u0003\u0002\"%\u0003\u0002/0\u0003\u000223\u0003\u000279\u0003\u0002:;\u0002ǅ\u0002\\\u0003\u0002\u0002\u0002\u0004`\u0003\u0002\u0002\u0002\u0006b\u0003\u0002\u0002\u0002\b±\u0003\u0002\u0002\u0002\n·\u0003\u0002\u0002\u0002\f¹\u0003\u0002\u0002\u0002\u000eÑ\u0003\u0002\u0002\u0002\u0010Õ\u0003\u0002\u0002\u0002\u0012Ý\u0003\u0002\u0002\u0002\u0014á\u0003\u0002\u0002\u0002\u0016ã\u0003\u0002\u0002\u0002\u0018å\u0003\u0002\u0002\u0002\u001aì\u0003\u0002\u0002\u0002\u001cø\u0003\u0002\u0002\u0002\u001eú\u0003\u0002\u0002\u0002 ÿ\u0003\u0002\u0002\u0002\"ć\u0003\u0002\u0002\u0002$ĉ\u0003\u0002\u0002\u0002&Č\u0003\u0002\u0002\u0002(Ĕ\u0003\u0002\u0002\u0002*Ĝ\u0003\u0002\u0002\u0002,Ğ\u0003\u0002\u0002\u0002.Ĭ\u0003\u0002\u0002\u00020Į\u0003\u0002\u0002\u00022Ĳ\u0003\u0002\u0002\u00024Ł\u0003\u0002\u0002\u00026Ŏ\u0003\u0002\u0002\u00028Ő\u0003\u0002\u0002\u0002:ś\u0003\u0002\u0002\u0002<ţ\u0003\u0002\u0002\u0002>ŧ\u0003\u0002\u0002\u0002@ũ\u0003\u0002\u0002\u0002Bŭ\u0003\u0002\u0002\u0002Dů\u0003\u0002\u0002\u0002FŶ\u0003\u0002\u0002\u0002Hž\u0003\u0002\u0002\u0002JƆ\u0003\u0002\u0002\u0002Lƈ\u0003\u0002\u0002\u0002NƐ\u0003\u0002\u0002\u0002PƘ\u0003\u0002\u0002\u0002Rƚ\u0003\u0002\u0002\u0002TƜ\u0003\u0002\u0002\u0002VƤ\u0003\u0002\u0002\u0002XƦ\u0003\u0002\u0002\u0002ZƮ\u0003\u0002\u0002\u0002\\]\t\u0002\u0002\u0002]\u0003\u0003\u0002\u0002\u0002^a\u0007k\u0002\u0002_a\u0005\u0002\u0002\u0002`^\u0003\u0002\u0002\u0002`_\u0003\u0002\u0002\u0002a\u0005\u0003\u0002\u0002\u0002bd\u0007\u0010\u0002\u0002ce\u0005\b\u0005\u0002dc\u0003\u0002\u0002\u0002ef\u0003\u0002\u0002\u0002fd\u0003\u0002\u0002\u0002fg\u0003\u0002\u0002\u0002gh\u0003\u0002\u0002\u0002hi\u0007\u0012\u0002\u0002im\u0005&\u0014\u0002jk\u0007\u0017\u0002\u0002kl\u0007\u0018\u0002\u0002ln\u0005*\u0016\u0002mj\u0003\u0002\u0002\u0002mn\u0003\u0002\u0002\u0002nq\u0003\u0002\u0002\u0002op\u0007\u0019\u0002\u0002pr\u0005,\u0017\u0002qo\u0003\u0002\u0002\u0002qr\u0003\u0002\u0002\u0002rz\u0003\u0002\u0002\u0002sx\u0007&\u0002\u0002tu\u0007'\u0002\u0002uv\u0007(\u0002\u0002vy\u0005:\u001e\u0002wy\u00050\u0019\u0002xt\u0003\u0002\u0002\u0002xw\u0003\u0002\u0002\u0002y{\u0003\u0002\u0002\u0002zs\u0003\u0002\u0002\u0002z{\u0003\u0002\u0002\u0002{\u008f\u0003\u0002\u0002\u0002|}\u0007)\u0002\u0002}\u0089\u0007*\u0002\u0002~\u008a\u0005F$\u0002\u007f\u0080\u0007+\u0002\u0002\u0080\u0081\u0007\u0003\u0002\u0002\u0081\u0082\u0005H%\u0002\u0082\u0083\u0007\u0004\u0002\u0002\u0083\u008a\u0003\u0002\u0002\u0002\u0084\u0085\u0007,\u0002\u0002\u0085\u0086\u0007\u0003\u0002\u0002\u0086\u0087\u0005H%\u0002\u0087\u0088\u0007\u0004\u0002\u0002\u0088\u008a\u0003\u0002\u0002\u0002\u0089~\u0003\u0002\u0002\u0002\u0089\u007f\u0003\u0002\u0002\u0002\u0089\u0084\u0003\u0002\u0002\u0002\u008a\u008d\u0003\u0002\u0002\u0002\u008b\u008c\u0007-\u0002\u0002\u008c\u008e\u0005J&\u0002\u008d\u008b\u0003\u0002\u0002\u0002\u008d\u008e\u0003\u0002\u0002\u0002\u008e\u0090\u0003\u0002\u0002\u0002\u008f|\u0003\u0002\u0002\u0002\u008f\u0090\u0003\u0002\u0002\u0002\u0090\u0094\u0003\u0002\u0002\u0002\u0091\u0092\u0007.\u0002\u0002\u0092\u0093\u0007*\u0002\u0002\u0093\u0095\u0005L'\u0002\u0094\u0091\u0003\u0002\u0002\u0002\u0094\u0095\u0003\u0002\u0002\u0002\u0095\u0098\u0003\u0002\u0002\u0002\u0096\u0097\u00074\u0002\u0002\u0097\u0099\u0005P)\u0002\u0098\u0096\u0003\u0002\u0002\u0002\u0098\u0099\u0003\u0002\u0002\u0002\u0099\u009c\u0003\u0002\u0002\u0002\u009a\u009b\u00075\u0002\u0002\u009b\u009d\u0005R*\u0002\u009c\u009a\u0003\u0002\u0002\u0002\u009c\u009d\u0003\u0002\u0002\u0002\u009d \u0003\u0002\u0002\u0002\u009e\u009f\u00076\u0002\u0002\u009f¡\u0005T+\u0002 \u009e\u0003\u0002\u0002\u0002 ¡\u0003\u0002\u0002\u0002¡¤\u0003\u0002\u0002\u0002¢£\u00079\u0002\u0002£¥\u0005X-\u0002¤¢\u0003\u0002\u0002\u0002¤¥\u0003\u0002\u0002\u0002¥¦\u0003\u0002\u0002\u0002¦§\u0007\u0002\u0002\u0003§\u0007\u0003\u0002\u0002\u0002¨²\u0007\u0005\u0002\u0002©®\u0005\n\u0006\u0002ª«\u0007\u0006\u0002\u0002«\u00ad\u0005\n\u0006\u0002¬ª\u0003\u0002\u0002\u0002\u00ad°\u0003\u0002\u0002\u0002®¬\u0003\u0002\u0002\u0002®¯\u0003\u0002\u0002\u0002¯²\u0003\u0002\u0002\u0002°®\u0003\u0002\u0002\u0002±¨\u0003\u0002\u0002\u0002±©\u0003\u0002\u0002\u0002²\t\u0003\u0002\u0002\u0002³¸\u0005\f\u0007\u0002´¸\u0005\u000e\b\u0002µ¸\u0005\u0012\n\u0002¶¸\u0005\u001a\u000e\u0002·³\u0003\u0002\u0002\u0002·´\u0003\u0002\u0002\u0002·µ\u0003\u0002\u0002\u0002·¶\u0003\u0002\u0002\u0002¸\u000b\u0003\u0002\u0002\u0002¹º\u0007\u0003\u0002\u0002º»\u0007\u0010\u0002\u0002»¼\u0005\b\u0005\u0002¼½\u0007\u0012\u0002\u0002½À\u0005&\u0014\u0002¾¿\u0007\u0019\u0002\u0002¿Á\u0005,\u0017\u0002À¾\u0003\u0002\u0002\u0002ÀÁ\u0003\u0002\u0002\u0002ÁÅ\u0003\u0002\u0002\u0002ÂÃ\u0007.\u0002\u0002ÃÄ\u0007*\u0002\u0002ÄÆ\u0005L'\u0002ÅÂ\u0003\u0002\u0002\u0002ÅÆ\u0003\u0002\u0002\u0002ÆÉ\u0003\u0002\u0002\u0002ÇÈ\u00074\u0002\u0002ÈÊ\u0005P)\u0002ÉÇ\u0003\u0002\u0002\u0002ÉÊ\u0003\u0002\u0002\u0002ÊÍ\u0003\u0002\u0002\u0002ËÌ\u00075\u0002\u0002ÌÎ\u0005R*\u0002ÍË\u0003\u0002\u0002\u0002ÍÎ\u0003\u0002\u0002\u0002ÎÏ\u0003\u0002\u0002\u0002ÏÐ\u0007\u0004\u0002\u0002Ð\r\u0003\u0002\u0002\u0002ÑÓ\u0005\u0010\t\u0002ÒÔ\u0005\u0014\u000b\u0002ÓÒ\u0003\u0002\u0002\u0002ÓÔ\u0003\u0002\u0002\u0002Ô\u000f\u0003\u0002\u0002\u0002ÕÚ\u0005\u0004\u0003\u0002Ö×\u0007\u0007\u0002\u0002×Ù\u0005\u0004\u0003\u0002ØÖ\u0003\u0002\u0002\u0002ÙÜ\u0003\u0002\u0002\u0002ÚØ\u0003\u0002\u0002\u0002ÚÛ\u0003\u0002\u0002\u0002Û\u0011\u0003\u0002\u0002\u0002ÜÚ\u0003\u0002\u0002\u0002Ýß\u0005\u0018\r\u0002Þà\u0005\u0014\u000b\u0002ßÞ\u0003\u0002\u0002\u0002ßà\u0003\u0002\u0002\u0002à\u0013\u0003\u0002\u0002\u0002áâ\u0005\u0004\u0003\u0002â\u0015\u0003\u0002\u0002\u0002ãä\u0005\u0004\u0003\u0002ä\u0017\u0003\u0002\u0002\u0002åæ\u0005\u0016\f\u0002æè\u0007\u0003\u0002\u0002çé\u0005\n\u0006\u0002èç\u0003\u0002\u0002\u0002èé\u0003\u0002\u0002\u0002éê\u0003\u0002\u0002\u0002êë\u0007\u0004\u0002\u0002ë\u0019\u0003\u0002\u0002\u0002ìí\u0007\u0011\u0002\u0002íï\u0005\u001c\u000f\u0002îð\u0005\u001e\u0010\u0002ïî\u0003\u0002\u0002\u0002ðñ\u0003\u0002\u0002\u0002ñï\u0003\u0002\u0002\u0002ñò\u0003\u0002\u0002\u0002òô\u0003\u0002\u0002\u0002óõ\u0005$\u0013\u0002ôó\u0003\u0002\u0002\u0002ôõ\u0003\u0002\u0002\u0002õö\u0003\u0002\u0002\u0002ö÷\u0007\u0016\u0002\u0002÷\u001b\u0003\u0002\u0002\u0002øù\u0005\u0004\u0003\u0002ù\u001d\u0003\u0002\u0002\u0002úû\u0007\u0013\u0002\u0002ûü\u0005\"\u0012\u0002üý\u0007\u0014\u0002\u0002ýþ\u0005 \u0011\u0002þ\u001f\u0003\u0002\u0002\u0002ÿĄ\u0005\u000e\b\u0002Āā\u0007\u0006\u0002\u0002āă\u0005\u000e\b\u0002ĂĀ\u0003\u0002\u0002\u0002ăĆ\u0003\u0002\u0002\u0002ĄĂ\u0003\u0002\u0002\u0002Ąą\u0003\u0002\u0002\u0002ą!\u0003\u0002\u0002\u0002ĆĄ\u0003\u0002\u0002\u0002ćĈ\u0005\u0004\u0003\u0002Ĉ#\u0003\u0002\u0002\u0002ĉĊ\u0007\u0015\u0002\u0002Ċċ\u0005 \u0011\u0002ċ%\u0003\u0002\u0002\u0002Čđ\u0005(\u0015\u0002čĎ\u0007\u0006\u0002\u0002ĎĐ\u0005(\u0015\u0002ďč\u0003\u0002\u0002\u0002Đē\u0003\u0002\u0002\u0002đď\u0003\u0002\u0002\u0002đĒ\u0003\u0002\u0002\u0002Ē'\u0003\u0002\u0002\u0002ēđ\u0003\u0002\u0002\u0002Ĕę\u0005\u0004\u0003\u0002ĕĖ\u0007\u0007\u0002\u0002ĖĘ\u0005\u0004\u0003\u0002ėĕ\u0003\u0002\u0002\u0002Ęě\u0003\u0002\u0002\u0002ęė\u0003\u0002\u0002\u0002ęĚ\u0003\u0002\u0002\u0002Ě)\u0003\u0002\u0002\u0002ěę\u0003\u0002\u0002\u0002Ĝĝ\u0005\u0004\u0003\u0002ĝ+\u0003\u0002\u0002\u0002ĞĤ\u0005.\u0018\u0002ğĠ\u00052\u001a\u0002Ġġ\u0005.\u0018\u0002ġģ\u0003\u0002\u0002\u0002Ģğ\u0003\u0002\u0002\u0002ģĦ\u0003\u0002\u0002\u0002ĤĢ\u0003\u0002\u0002\u0002Ĥĥ\u0003\u0002\u0002\u0002ĥ-\u0003\u0002\u0002\u0002ĦĤ\u0003\u0002\u0002\u0002ħĨ\u0007\u0003\u0002\u0002Ĩĩ\u0005,\u0017\u0002ĩĪ\u0007\u0004\u0002\u0002Īĭ\u0003\u0002\u0002\u0002īĭ\u00050\u0019\u0002Ĭħ\u0003\u0002\u0002\u0002Ĭī\u0003\u0002\u0002\u0002ĭ/\u0003\u0002\u0002\u0002Įį\u0005\n\u0006\u0002įİ\u00054\u001b\u0002İı\u00056\u001c\u0002ı1\u0003\u0002\u0002\u0002Ĳĳ\t\u0003\u0002\u0002ĳ3\u0003\u0002\u0002\u0002Ĵł\u0007\b\u0002\u0002ĵł\u0007\t\u0002\u0002Ķł\u0007\n\u0002\u0002ķł\u0007\u000b\u0002\u0002ĸł\u0007\f\u0002\u0002Ĺł\u0007\r\u0002\u0002ĺł\u0007\u000e\u0002\u0002Ļł\u0007\u001a\u0002\u0002ļł\u0007\u001b\u0002\u0002Ľľ\u0007\u001c\u0002\u0002ľł\u0007\u001b\u0002\u0002Ŀł\u0007\u001d\u0002\u0002ŀł\u0007\u001e\u0002\u0002ŁĴ\u0003\u0002\u0002\u0002Łĵ\u0003\u0002\u0002\u0002ŁĶ\u0003\u0002\u0002\u0002Łķ\u0003\u0002\u0002\u0002Łĸ\u0003\u0002\u0002\u0002ŁĹ\u0003\u0002\u0002\u0002Łĺ\u0003\u0002\u0002\u0002ŁĻ\u0003\u0002\u0002\u0002Łļ\u0003\u0002\u0002\u0002ŁĽ\u0003\u0002\u0002\u0002ŁĿ\u0003\u0002\u0002\u0002Łŀ\u0003\u0002\u0002\u0002ł5\u0003\u0002\u0002\u0002Ńŏ\u0007>\u0002\u0002ńŏ\u0007?\u0002\u0002Ņŏ\u0007@\u0002\u0002ņŏ\u0007i\u0002\u0002Ňŏ\u0007\u001f\u0002\u0002ňŏ\u00058\u001d\u0002ŉŏ\u0005\f\u0007\u0002Ŋŏ\u0007<\u0002\u0002ŋŏ\u0007=\u0002\u0002Ōŏ\u0005\u0004\u0003\u0002ōŏ\u0007j\u0002\u0002ŎŃ\u0003\u0002\u0002\u0002Ŏń\u0003\u0002\u0002\u0002ŎŅ\u0003\u0002\u0002\u0002Ŏņ\u0003\u0002\u0002\u0002ŎŇ\u0003\u0002\u0002\u0002Ŏň\u0003\u0002\u0002\u0002Ŏŉ\u0003\u0002\u0002\u0002ŎŊ\u0003\u0002\u0002\u0002Ŏŋ\u0003\u0002\u0002\u0002ŎŌ\u0003\u0002\u0002\u0002Ŏō\u0003\u0002\u0002\u0002ŏ7\u0003\u0002\u0002\u0002Őő\u0007\u0003\u0002\u0002őŖ\u00056\u001c\u0002Œœ\u0007\u0006\u0002\u0002œŕ\u00056\u001c\u0002ŔŒ\u0003\u0002\u0002\u0002ŕŘ\u0003\u0002\u0002\u0002ŖŔ\u0003\u0002\u0002\u0002Ŗŗ\u0003\u0002\u0002\u0002ŗř\u0003\u0002\u0002\u0002ŘŖ\u0003\u0002\u0002\u0002řŚ\u0007\u0004\u0002\u0002Ś9\u0003\u0002\u0002\u0002śŠ\u0005<\u001f\u0002Ŝŝ\u0007 \u0002\u0002ŝş\u0005<\u001f\u0002ŞŜ\u0003\u0002\u0002\u0002şŢ\u0003\u0002\u0002\u0002ŠŞ\u0003\u0002\u0002\u0002Šš\u0003\u0002\u0002\u0002š;\u0003\u0002\u0002\u0002ŢŠ\u0003\u0002\u0002\u0002ţŤ\u0005> \u0002Ťť\u0005@!\u0002ťŦ\u0005B\"\u0002Ŧ=\u0003\u0002\u0002\u0002ŧŨ\u0005\u0004\u0003\u0002Ũ?\u0003\u0002\u0002\u0002ũŪ\t\u0004\u0002\u0002ŪA\u0003\u0002\u0002\u0002ūŮ\u0005\u0004\u0003\u0002ŬŮ\u0005D#\u0002ŭū\u0003\u0002\u0002\u0002ŭŬ\u0003\u0002\u0002\u0002ŮC\u0003\u0002\u0002\u0002ůŰ\u0007\u0003\u0002\u0002Űű\u0005\u0004\u0003\u0002űŲ\u0007\u0006\u0002\u0002Ųų\u0005\u0004\u0003\u0002ųŴ\u0003\u0002\u0002\u0002Ŵŵ\u0007\u0004\u0002\u0002ŵE\u0003\u0002\u0002\u0002ŶŻ\u0005\n\u0006\u0002ŷŸ\u0007\u0006\u0002\u0002Ÿź\u0005\n\u0006\u0002Źŷ\u0003\u0002\u0002\u0002źŽ\u0003\u0002\u0002\u0002ŻŹ\u0003\u0002\u0002\u0002Żż\u0003\u0002\u0002\u0002żG\u0003\u0002\u0002\u0002ŽŻ\u0003\u0002\u0002\u0002žƃ\u0005\n\u0006\u0002ſƀ\u0007\u0006\u0002\u0002ƀƂ\u0005\n\u0006\u0002Ɓſ\u0003\u0002\u0002\u0002Ƃƅ\u0003\u0002\u0002\u0002ƃƁ\u0003\u0002\u0002\u0002ƃƄ\u0003\u0002\u0002\u0002ƄI\u0003\u0002\u0002\u0002ƅƃ\u0003\u0002\u0002\u0002ƆƇ\u0005,\u0017\u0002ƇK\u0003\u0002\u0002\u0002ƈƍ\u0005N(\u0002ƉƊ\u0007\u0006\u0002\u0002Ɗƌ\u0005N(\u0002ƋƉ\u0003\u0002\u0002\u0002ƌƏ\u0003\u0002\u0002\u0002ƍƋ\u0003\u0002\u0002\u0002ƍƎ\u0003\u0002\u0002\u0002ƎM\u0003\u0002\u0002\u0002Əƍ\u0003\u0002\u0002\u0002Ɛƒ\u0005\n\u0006\u0002ƑƓ\t\u0005\u0002\u0002ƒƑ\u0003\u0002\u0002\u0002ƒƓ\u0003\u0002\u0002\u0002ƓƖ\u0003\u0002\u0002\u0002Ɣƕ\u00071\u0002\u0002ƕƗ\t\u0006\u0002\u0002ƖƔ\u0003\u0002\u0002\u0002ƖƗ\u0003\u0002\u0002\u0002ƗO\u0003\u0002\u0002\u0002Ƙƙ\u0007?\u0002\u0002ƙQ\u0003\u0002\u0002\u0002ƚƛ\u0007?\u0002\u0002ƛS\u0003\u0002\u0002\u0002Ɯơ\u0005V,\u0002Ɲƞ\u0007\u0006\u0002\u0002ƞƠ\u0005V,\u0002ƟƝ\u0003\u0002\u0002\u0002Ơƣ\u0003\u0002\u0002\u0002ơƟ\u0003\u0002\u0002\u0002ơƢ\u0003\u0002\u0002\u0002ƢU\u0003\u0002\u0002\u0002ƣơ\u0003\u0002\u0002\u0002Ƥƥ\t\u0007\u0002\u0002ƥW\u0003\u0002\u0002\u0002Ʀƫ\u0005Z.\u0002Ƨƨ\u0007\u0006\u0002\u0002ƨƪ\u0005Z.\u0002ƩƧ\u0003\u0002\u0002\u0002ƪƭ\u0003\u0002\u0002\u0002ƫƩ\u0003\u0002\u0002\u0002ƫƬ\u0003\u0002\u0002\u0002ƬY\u0003\u0002\u0002\u0002ƭƫ\u0003\u0002\u0002\u0002ƮƯ\t\b\u0002\u0002Ư[\u0003\u0002\u0002\u0002.`fmqxz\u0089\u008d\u008f\u0094\u0098\u009c ¤®±·ÀÅÉÍÓÚßèñôĄđęĤĬŁŎŖŠŭŻƃƍƒƖơƫ";
   public static final ATN _ATN;

   private static String[] makeRuleNames() {
      return new String[]{"keyword", "id_or_keyword", "statement", "fieldList", "fieldElement", "subquery", "fieldName", "field", "functionCall", "alias", "functionName", "function", "typeOfClause", "typeOfField", "whenThenClause", "whenFieldList", "whenObjectType", "elseClause", "objectList", "objectType", "filterScope", "conditionExpressions", "conditionExpression", "fieldExpression", "logicalOperator", "comparisonOperator", "value", "set", "filteringExpression", "dataCategorySelection", "dataCategoryGroupName", "filteringSelector", "dataCategoryName", "dataCategoryList", "fieldGroupByList", "fieldSubtotalGroupByList", "havingConditionExpression", "fieldOrderByList", "fieldOrderByElement", "numberOfRowsToReturn", "numberOfRowsToSkip", "forClause", "forElement", "updateClause", "updateElement"};
   }

   private static String[] makeLiteralNames() {
      return new String[]{null, "'('", "')'", "'*'", "','", "'.'", "'='", "'!='", "'<'", "'>'", "'<='", "'>='", "'<>'", null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, "'\\''"};
   }

   private static String[] makeSymbolicNames() {
      return new String[]{null, null, null, null, null, null, null, null, null, null, null, null, null, "WHITESPACE", "SELECT", "TYPEOF", "FROM", "WHEN", "THEN", "ELSE", "END", "USING", "SCOPE", "WHERE", "LIKE", "IN", "NOT", "INCLUDES", "EXCLUDES", "NULL", "AND", "OR", "AT", "ABOVE", "BELOW", "ABOVE_OR_BELOW", "WITH", "DATA", "CATEGORY", "GROUP", "BY", "ROLLUP", "CUBE", "HAVING", "ORDER", "ASC", "DESC", "NULLS", "FIRST", "LAST", "LIMIT", "OFFSET", "FOR", "VIEW", "REFERENCE", "UPDATE", "TRACKING", "VIEWSTAT", "TRUE", "FALSE", "REAL", "INTEGER", "DATE_LITERAL", "DATE", "DATE_TIME", "YESTERDAY", "TODAY", "TOMORROW", "LAST_WEEK", "THIS_WEEK", "NEXT_WEEK", "LAST_MONTH", "THIS_MONTH", "NEXT_MONTH", "LAST_90_DAYS", "NEXT_90_DAYS", "LAST_N_DAYS_N", "NEXT_N_DAYS_N", "NEXT_N_WEEKS_N", "LAST_N_WEEKS_N", "NEXT_N_MONTHS_N", "LAST_N_MONTHS_N", "THIS_QUARTER", "LAST_QUARTER", "NEXT_QUARTER", "NEXT_N_QUARTERS_N", "LAST_N_QUARTERS_N", "THIS_YEAR", "LAST_YEAR", "NEXT_YEAR", "NEXT_N_YEARS_N", "LAST_N_YEARS_N", "THIS_FISCAL_QUARTER", "LAST_FISCAL_QUARTER", "NEXT_FISCAL_QUARTER", "NEXT_N_FISCAL_QUARTERS_N", "LAST_N_FISCAL_QUARTERS_N", "THIS_FISCAL_YEAR", "LAST_FISCAL_YEAR", "NEXT_FISCAL_YEAR", "NEXT_N_FISCAL_YEARS_N", "LAST_N_FISCAL_YEARS_N", "ESCAPED_QUOTE", "STRING", "EL", "IDENTIFIER"};
   }

   /** @deprecated */
   @Deprecated
   public String[] getTokenNames() {
      return tokenNames;
   }

   public Vocabulary getVocabulary() {
      return VOCABULARY;
   }

   public String getGrammarFileName() {
      return "SOQL.g4";
   }

   public String[] getRuleNames() {
      return ruleNames;
   }

   public String getSerializedATN() {
      return "\u0003悋Ꜫ脳맭䅼㯧瞆奤\u0003kƱ\u0004\u0002\t\u0002\u0004\u0003\t\u0003\u0004\u0004\t\u0004\u0004\u0005\t\u0005\u0004\u0006\t\u0006\u0004\u0007\t\u0007\u0004\b\t\b\u0004\t\t\t\u0004\n\t\n\u0004\u000b\t\u000b\u0004\f\t\f\u0004\r\t\r\u0004\u000e\t\u000e\u0004\u000f\t\u000f\u0004\u0010\t\u0010\u0004\u0011\t\u0011\u0004\u0012\t\u0012\u0004\u0013\t\u0013\u0004\u0014\t\u0014\u0004\u0015\t\u0015\u0004\u0016\t\u0016\u0004\u0017\t\u0017\u0004\u0018\t\u0018\u0004\u0019\t\u0019\u0004\u001a\t\u001a\u0004\u001b\t\u001b\u0004\u001c\t\u001c\u0004\u001d\t\u001d\u0004\u001e\t\u001e\u0004\u001f\t\u001f\u0004 \t \u0004!\t!\u0004\"\t\"\u0004#\t#\u0004$\t$\u0004%\t%\u0004&\t&\u0004'\t'\u0004(\t(\u0004)\t)\u0004*\t*\u0004+\t+\u0004,\t,\u0004-\t-\u0004.\t.\u0003\u0002\u0003\u0002\u0003\u0003\u0003\u0003\u0005\u0003a\n\u0003\u0003\u0004\u0003\u0004\u0006\u0004e\n\u0004\r\u0004\u000e\u0004f\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004n\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004r\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004y\n\u0004\u0005\u0004{\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u008a\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u008e\n\u0004\u0005\u0004\u0090\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u0095\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u0099\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u009d\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004¡\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004¥\n\u0004\u0003\u0004\u0003\u0004\u0003\u0005\u0003\u0005\u0003\u0005\u0003\u0005\u0007\u0005\u00ad\n\u0005\f\u0005\u000e\u0005°\u000b\u0005\u0005\u0005²\n\u0005\u0003\u0006\u0003\u0006\u0003\u0006\u0003\u0006\u0005\u0006¸\n\u0006\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0005\u0007Á\n\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0005\u0007Æ\n\u0007\u0003\u0007\u0003\u0007\u0005\u0007Ê\n\u0007\u0003\u0007\u0003\u0007\u0005\u0007Î\n\u0007\u0003\u0007\u0003\u0007\u0003\b\u0003\b\u0005\bÔ\n\b\u0003\t\u0003\t\u0003\t\u0007\tÙ\n\t\f\t\u000e\tÜ\u000b\t\u0003\n\u0003\n\u0005\nà\n\n\u0003\u000b\u0003\u000b\u0003\f\u0003\f\u0003\r\u0003\r\u0003\r\u0005\ré\n\r\u0003\r\u0003\r\u0003\u000e\u0003\u000e\u0003\u000e\u0006\u000eð\n\u000e\r\u000e\u000e\u000eñ\u0003\u000e\u0005\u000eõ\n\u000e\u0003\u000e\u0003\u000e\u0003\u000f\u0003\u000f\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0011\u0003\u0011\u0003\u0011\u0007\u0011ă\n\u0011\f\u0011\u000e\u0011Ć\u000b\u0011\u0003\u0012\u0003\u0012\u0003\u0013\u0003\u0013\u0003\u0013\u0003\u0014\u0003\u0014\u0003\u0014\u0007\u0014Đ\n\u0014\f\u0014\u000e\u0014ē\u000b\u0014\u0003\u0015\u0003\u0015\u0003\u0015\u0007\u0015Ę\n\u0015\f\u0015\u000e\u0015ě\u000b\u0015\u0003\u0016\u0003\u0016\u0003\u0017\u0003\u0017\u0003\u0017\u0003\u0017\u0007\u0017ģ\n\u0017\f\u0017\u000e\u0017Ħ\u000b\u0017\u0003\u0018\u0003\u0018\u0003\u0018\u0003\u0018\u0003\u0018\u0005\u0018ĭ\n\u0018\u0003\u0019\u0003\u0019\u0003\u0019\u0003\u0019\u0003\u001a\u0003\u001a\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0005\u001bł\n\u001b\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0005\u001cŏ\n\u001c\u0003\u001d\u0003\u001d\u0003\u001d\u0003\u001d\u0007\u001dŕ\n\u001d\f\u001d\u000e\u001dŘ\u000b\u001d\u0003\u001d\u0003\u001d\u0003\u001e\u0003\u001e\u0003\u001e\u0007\u001eş\n\u001e\f\u001e\u000e\u001eŢ\u000b\u001e\u0003\u001f\u0003\u001f\u0003\u001f\u0003\u001f\u0003 \u0003 \u0003!\u0003!\u0003\"\u0003\"\u0005\"Ů\n\"\u0003#\u0003#\u0003#\u0003#\u0003#\u0003#\u0003#\u0003$\u0003$\u0003$\u0007$ź\n$\f$\u000e$Ž\u000b$\u0003%\u0003%\u0003%\u0007%Ƃ\n%\f%\u000e%ƅ\u000b%\u0003&\u0003&\u0003'\u0003'\u0003'\u0007'ƌ\n'\f'\u000e'Ə\u000b'\u0003(\u0003(\u0005(Ɠ\n(\u0003(\u0003(\u0005(Ɨ\n(\u0003)\u0003)\u0003*\u0003*\u0003+\u0003+\u0003+\u0007+Ơ\n+\f+\u000e+ƣ\u000b+\u0003,\u0003,\u0003-\u0003-\u0003-\u0007-ƪ\n-\f-\u000e-ƭ\u000b-\u0003.\u0003.\u0003.\u0002\u0002/\u0002\u0004\u0006\b\n\f\u000e\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e \"$&(*,.02468:<>@BDFHJLNPRTVXZ\u0002\t\u0004\u0002))..\u0004\u0002\u001c\u001c !\u0003\u0002\"%\u0003\u0002/0\u0003\u000223\u0003\u000279\u0003\u0002:;\u0002ǅ\u0002\\\u0003\u0002\u0002\u0002\u0004`\u0003\u0002\u0002\u0002\u0006b\u0003\u0002\u0002\u0002\b±\u0003\u0002\u0002\u0002\n·\u0003\u0002\u0002\u0002\f¹\u0003\u0002\u0002\u0002\u000eÑ\u0003\u0002\u0002\u0002\u0010Õ\u0003\u0002\u0002\u0002\u0012Ý\u0003\u0002\u0002\u0002\u0014á\u0003\u0002\u0002\u0002\u0016ã\u0003\u0002\u0002\u0002\u0018å\u0003\u0002\u0002\u0002\u001aì\u0003\u0002\u0002\u0002\u001cø\u0003\u0002\u0002\u0002\u001eú\u0003\u0002\u0002\u0002 ÿ\u0003\u0002\u0002\u0002\"ć\u0003\u0002\u0002\u0002$ĉ\u0003\u0002\u0002\u0002&Č\u0003\u0002\u0002\u0002(Ĕ\u0003\u0002\u0002\u0002*Ĝ\u0003\u0002\u0002\u0002,Ğ\u0003\u0002\u0002\u0002.Ĭ\u0003\u0002\u0002\u00020Į\u0003\u0002\u0002\u00022Ĳ\u0003\u0002\u0002\u00024Ł\u0003\u0002\u0002\u00026Ŏ\u0003\u0002\u0002\u00028Ő\u0003\u0002\u0002\u0002:ś\u0003\u0002\u0002\u0002<ţ\u0003\u0002\u0002\u0002>ŧ\u0003\u0002\u0002\u0002@ũ\u0003\u0002\u0002\u0002Bŭ\u0003\u0002\u0002\u0002Dů\u0003\u0002\u0002\u0002FŶ\u0003\u0002\u0002\u0002Hž\u0003\u0002\u0002\u0002JƆ\u0003\u0002\u0002\u0002Lƈ\u0003\u0002\u0002\u0002NƐ\u0003\u0002\u0002\u0002PƘ\u0003\u0002\u0002\u0002Rƚ\u0003\u0002\u0002\u0002TƜ\u0003\u0002\u0002\u0002VƤ\u0003\u0002\u0002\u0002XƦ\u0003\u0002\u0002\u0002ZƮ\u0003\u0002\u0002\u0002\\]\t\u0002\u0002\u0002]\u0003\u0003\u0002\u0002\u0002^a\u0007k\u0002\u0002_a\u0005\u0002\u0002\u0002`^\u0003\u0002\u0002\u0002`_\u0003\u0002\u0002\u0002a\u0005\u0003\u0002\u0002\u0002bd\u0007\u0010\u0002\u0002ce\u0005\b\u0005\u0002dc\u0003\u0002\u0002\u0002ef\u0003\u0002\u0002\u0002fd\u0003\u0002\u0002\u0002fg\u0003\u0002\u0002\u0002gh\u0003\u0002\u0002\u0002hi\u0007\u0012\u0002\u0002im\u0005&\u0014\u0002jk\u0007\u0017\u0002\u0002kl\u0007\u0018\u0002\u0002ln\u0005*\u0016\u0002mj\u0003\u0002\u0002\u0002mn\u0003\u0002\u0002\u0002nq\u0003\u0002\u0002\u0002op\u0007\u0019\u0002\u0002pr\u0005,\u0017\u0002qo\u0003\u0002\u0002\u0002qr\u0003\u0002\u0002\u0002rz\u0003\u0002\u0002\u0002sx\u0007&\u0002\u0002tu\u0007'\u0002\u0002uv\u0007(\u0002\u0002vy\u0005:\u001e\u0002wy\u00050\u0019\u0002xt\u0003\u0002\u0002\u0002xw\u0003\u0002\u0002\u0002y{\u0003\u0002\u0002\u0002zs\u0003\u0002\u0002\u0002z{\u0003\u0002\u0002\u0002{\u008f\u0003\u0002\u0002\u0002|}\u0007)\u0002\u0002}\u0089\u0007*\u0002\u0002~\u008a\u0005F$\u0002\u007f\u0080\u0007+\u0002\u0002\u0080\u0081\u0007\u0003\u0002\u0002\u0081\u0082\u0005H%\u0002\u0082\u0083\u0007\u0004\u0002\u0002\u0083\u008a\u0003\u0002\u0002\u0002\u0084\u0085\u0007,\u0002\u0002\u0085\u0086\u0007\u0003\u0002\u0002\u0086\u0087\u0005H%\u0002\u0087\u0088\u0007\u0004\u0002\u0002\u0088\u008a\u0003\u0002\u0002\u0002\u0089~\u0003\u0002\u0002\u0002\u0089\u007f\u0003\u0002\u0002\u0002\u0089\u0084\u0003\u0002\u0002\u0002\u008a\u008d\u0003\u0002\u0002\u0002\u008b\u008c\u0007-\u0002\u0002\u008c\u008e\u0005J&\u0002\u008d\u008b\u0003\u0002\u0002\u0002\u008d\u008e\u0003\u0002\u0002\u0002\u008e\u0090\u0003\u0002\u0002\u0002\u008f|\u0003\u0002\u0002\u0002\u008f\u0090\u0003\u0002\u0002\u0002\u0090\u0094\u0003\u0002\u0002\u0002\u0091\u0092\u0007.\u0002\u0002\u0092\u0093\u0007*\u0002\u0002\u0093\u0095\u0005L'\u0002\u0094\u0091\u0003\u0002\u0002\u0002\u0094\u0095\u0003\u0002\u0002\u0002\u0095\u0098\u0003\u0002\u0002\u0002\u0096\u0097\u00074\u0002\u0002\u0097\u0099\u0005P)\u0002\u0098\u0096\u0003\u0002\u0002\u0002\u0098\u0099\u0003\u0002\u0002\u0002\u0099\u009c\u0003\u0002\u0002\u0002\u009a\u009b\u00075\u0002\u0002\u009b\u009d\u0005R*\u0002\u009c\u009a\u0003\u0002\u0002\u0002\u009c\u009d\u0003\u0002\u0002\u0002\u009d \u0003\u0002\u0002\u0002\u009e\u009f\u00076\u0002\u0002\u009f¡\u0005T+\u0002 \u009e\u0003\u0002\u0002\u0002 ¡\u0003\u0002\u0002\u0002¡¤\u0003\u0002\u0002\u0002¢£\u00079\u0002\u0002£¥\u0005X-\u0002¤¢\u0003\u0002\u0002\u0002¤¥\u0003\u0002\u0002\u0002¥¦\u0003\u0002\u0002\u0002¦§\u0007\u0002\u0002\u0003§\u0007\u0003\u0002\u0002\u0002¨²\u0007\u0005\u0002\u0002©®\u0005\n\u0006\u0002ª«\u0007\u0006\u0002\u0002«\u00ad\u0005\n\u0006\u0002¬ª\u0003\u0002\u0002\u0002\u00ad°\u0003\u0002\u0002\u0002®¬\u0003\u0002\u0002\u0002®¯\u0003\u0002\u0002\u0002¯²\u0003\u0002\u0002\u0002°®\u0003\u0002\u0002\u0002±¨\u0003\u0002\u0002\u0002±©\u0003\u0002\u0002\u0002²\t\u0003\u0002\u0002\u0002³¸\u0005\f\u0007\u0002´¸\u0005\u000e\b\u0002µ¸\u0005\u0012\n\u0002¶¸\u0005\u001a\u000e\u0002·³\u0003\u0002\u0002\u0002·´\u0003\u0002\u0002\u0002·µ\u0003\u0002\u0002\u0002·¶\u0003\u0002\u0002\u0002¸\u000b\u0003\u0002\u0002\u0002¹º\u0007\u0003\u0002\u0002º»\u0007\u0010\u0002\u0002»¼\u0005\b\u0005\u0002¼½\u0007\u0012\u0002\u0002½À\u0005&\u0014\u0002¾¿\u0007\u0019\u0002\u0002¿Á\u0005,\u0017\u0002À¾\u0003\u0002\u0002\u0002ÀÁ\u0003\u0002\u0002\u0002ÁÅ\u0003\u0002\u0002\u0002ÂÃ\u0007.\u0002\u0002ÃÄ\u0007*\u0002\u0002ÄÆ\u0005L'\u0002ÅÂ\u0003\u0002\u0002\u0002ÅÆ\u0003\u0002\u0002\u0002ÆÉ\u0003\u0002\u0002\u0002ÇÈ\u00074\u0002\u0002ÈÊ\u0005P)\u0002ÉÇ\u0003\u0002\u0002\u0002ÉÊ\u0003\u0002\u0002\u0002ÊÍ\u0003\u0002\u0002\u0002ËÌ\u00075\u0002\u0002ÌÎ\u0005R*\u0002ÍË\u0003\u0002\u0002\u0002ÍÎ\u0003\u0002\u0002\u0002ÎÏ\u0003\u0002\u0002\u0002ÏÐ\u0007\u0004\u0002\u0002Ð\r\u0003\u0002\u0002\u0002ÑÓ\u0005\u0010\t\u0002ÒÔ\u0005\u0014\u000b\u0002ÓÒ\u0003\u0002\u0002\u0002ÓÔ\u0003\u0002\u0002\u0002Ô\u000f\u0003\u0002\u0002\u0002ÕÚ\u0005\u0004\u0003\u0002Ö×\u0007\u0007\u0002\u0002×Ù\u0005\u0004\u0003\u0002ØÖ\u0003\u0002\u0002\u0002ÙÜ\u0003\u0002\u0002\u0002ÚØ\u0003\u0002\u0002\u0002ÚÛ\u0003\u0002\u0002\u0002Û\u0011\u0003\u0002\u0002\u0002ÜÚ\u0003\u0002\u0002\u0002Ýß\u0005\u0018\r\u0002Þà\u0005\u0014\u000b\u0002ßÞ\u0003\u0002\u0002\u0002ßà\u0003\u0002\u0002\u0002à\u0013\u0003\u0002\u0002\u0002áâ\u0005\u0004\u0003\u0002â\u0015\u0003\u0002\u0002\u0002ãä\u0005\u0004\u0003\u0002ä\u0017\u0003\u0002\u0002\u0002åæ\u0005\u0016\f\u0002æè\u0007\u0003\u0002\u0002çé\u0005\n\u0006\u0002èç\u0003\u0002\u0002\u0002èé\u0003\u0002\u0002\u0002éê\u0003\u0002\u0002\u0002êë\u0007\u0004\u0002\u0002ë\u0019\u0003\u0002\u0002\u0002ìí\u0007\u0011\u0002\u0002íï\u0005\u001c\u000f\u0002îð\u0005\u001e\u0010\u0002ïî\u0003\u0002\u0002\u0002ðñ\u0003\u0002\u0002\u0002ñï\u0003\u0002\u0002\u0002ñò\u0003\u0002\u0002\u0002òô\u0003\u0002\u0002\u0002óõ\u0005$\u0013\u0002ôó\u0003\u0002\u0002\u0002ôõ\u0003\u0002\u0002\u0002õö\u0003\u0002\u0002\u0002ö÷\u0007\u0016\u0002\u0002÷\u001b\u0003\u0002\u0002\u0002øù\u0005\u0004\u0003\u0002ù\u001d\u0003\u0002\u0002\u0002úû\u0007\u0013\u0002\u0002ûü\u0005\"\u0012\u0002üý\u0007\u0014\u0002\u0002ýþ\u0005 \u0011\u0002þ\u001f\u0003\u0002\u0002\u0002ÿĄ\u0005\u000e\b\u0002Āā\u0007\u0006\u0002\u0002āă\u0005\u000e\b\u0002ĂĀ\u0003\u0002\u0002\u0002ăĆ\u0003\u0002\u0002\u0002ĄĂ\u0003\u0002\u0002\u0002Ąą\u0003\u0002\u0002\u0002ą!\u0003\u0002\u0002\u0002ĆĄ\u0003\u0002\u0002\u0002ćĈ\u0005\u0004\u0003\u0002Ĉ#\u0003\u0002\u0002\u0002ĉĊ\u0007\u0015\u0002\u0002Ċċ\u0005 \u0011\u0002ċ%\u0003\u0002\u0002\u0002Čđ\u0005(\u0015\u0002čĎ\u0007\u0006\u0002\u0002ĎĐ\u0005(\u0015\u0002ďč\u0003\u0002\u0002\u0002Đē\u0003\u0002\u0002\u0002đď\u0003\u0002\u0002\u0002đĒ\u0003\u0002\u0002\u0002Ē'\u0003\u0002\u0002\u0002ēđ\u0003\u0002\u0002\u0002Ĕę\u0005\u0004\u0003\u0002ĕĖ\u0007\u0007\u0002\u0002ĖĘ\u0005\u0004\u0003\u0002ėĕ\u0003\u0002\u0002\u0002Ęě\u0003\u0002\u0002\u0002ęė\u0003\u0002\u0002\u0002ęĚ\u0003\u0002\u0002\u0002Ě)\u0003\u0002\u0002\u0002ěę\u0003\u0002\u0002\u0002Ĝĝ\u0005\u0004\u0003\u0002ĝ+\u0003\u0002\u0002\u0002ĞĤ\u0005.\u0018\u0002ğĠ\u00052\u001a\u0002Ġġ\u0005.\u0018\u0002ġģ\u0003\u0002\u0002\u0002Ģğ\u0003\u0002\u0002\u0002ģĦ\u0003\u0002\u0002\u0002ĤĢ\u0003\u0002\u0002\u0002Ĥĥ\u0003\u0002\u0002\u0002ĥ-\u0003\u0002\u0002\u0002ĦĤ\u0003\u0002\u0002\u0002ħĨ\u0007\u0003\u0002\u0002Ĩĩ\u0005,\u0017\u0002ĩĪ\u0007\u0004\u0002\u0002Īĭ\u0003\u0002\u0002\u0002īĭ\u00050\u0019\u0002Ĭħ\u0003\u0002\u0002\u0002Ĭī\u0003\u0002\u0002\u0002ĭ/\u0003\u0002\u0002\u0002Įį\u0005\n\u0006\u0002įİ\u00054\u001b\u0002İı\u00056\u001c\u0002ı1\u0003\u0002\u0002\u0002Ĳĳ\t\u0003\u0002\u0002ĳ3\u0003\u0002\u0002\u0002Ĵł\u0007\b\u0002\u0002ĵł\u0007\t\u0002\u0002Ķł\u0007\n\u0002\u0002ķł\u0007\u000b\u0002\u0002ĸł\u0007\f\u0002\u0002Ĺł\u0007\r\u0002\u0002ĺł\u0007\u000e\u0002\u0002Ļł\u0007\u001a\u0002\u0002ļł\u0007\u001b\u0002\u0002Ľľ\u0007\u001c\u0002\u0002ľł\u0007\u001b\u0002\u0002Ŀł\u0007\u001d\u0002\u0002ŀł\u0007\u001e\u0002\u0002ŁĴ\u0003\u0002\u0002\u0002Łĵ\u0003\u0002\u0002\u0002ŁĶ\u0003\u0002\u0002\u0002Łķ\u0003\u0002\u0002\u0002Łĸ\u0003\u0002\u0002\u0002ŁĹ\u0003\u0002\u0002\u0002Łĺ\u0003\u0002\u0002\u0002ŁĻ\u0003\u0002\u0002\u0002Łļ\u0003\u0002\u0002\u0002ŁĽ\u0003\u0002\u0002\u0002ŁĿ\u0003\u0002\u0002\u0002Łŀ\u0003\u0002\u0002\u0002ł5\u0003\u0002\u0002\u0002Ńŏ\u0007>\u0002\u0002ńŏ\u0007?\u0002\u0002Ņŏ\u0007@\u0002\u0002ņŏ\u0007i\u0002\u0002Ňŏ\u0007\u001f\u0002\u0002ňŏ\u00058\u001d\u0002ŉŏ\u0005\f\u0007\u0002Ŋŏ\u0007<\u0002\u0002ŋŏ\u0007=\u0002\u0002Ōŏ\u0005\u0004\u0003\u0002ōŏ\u0007j\u0002\u0002ŎŃ\u0003\u0002\u0002\u0002Ŏń\u0003\u0002\u0002\u0002ŎŅ\u0003\u0002\u0002\u0002Ŏņ\u0003\u0002\u0002\u0002ŎŇ\u0003\u0002\u0002\u0002Ŏň\u0003\u0002\u0002\u0002Ŏŉ\u0003\u0002\u0002\u0002ŎŊ\u0003\u0002\u0002\u0002Ŏŋ\u0003\u0002\u0002\u0002ŎŌ\u0003\u0002\u0002\u0002Ŏō\u0003\u0002\u0002\u0002ŏ7\u0003\u0002\u0002\u0002Őő\u0007\u0003\u0002\u0002őŖ\u00056\u001c\u0002Œœ\u0007\u0006\u0002\u0002œŕ\u00056\u001c\u0002ŔŒ\u0003\u0002\u0002\u0002ŕŘ\u0003\u0002\u0002\u0002ŖŔ\u0003\u0002\u0002\u0002Ŗŗ\u0003\u0002\u0002\u0002ŗř\u0003\u0002\u0002\u0002ŘŖ\u0003\u0002\u0002\u0002řŚ\u0007\u0004\u0002\u0002Ś9\u0003\u0002\u0002\u0002śŠ\u0005<\u001f\u0002Ŝŝ\u0007 \u0002\u0002ŝş\u0005<\u001f\u0002ŞŜ\u0003\u0002\u0002\u0002şŢ\u0003\u0002\u0002\u0002ŠŞ\u0003\u0002\u0002\u0002Šš\u0003\u0002\u0002\u0002š;\u0003\u0002\u0002\u0002ŢŠ\u0003\u0002\u0002\u0002ţŤ\u0005> \u0002Ťť\u0005@!\u0002ťŦ\u0005B\"\u0002Ŧ=\u0003\u0002\u0002\u0002ŧŨ\u0005\u0004\u0003\u0002Ũ?\u0003\u0002\u0002\u0002ũŪ\t\u0004\u0002\u0002ŪA\u0003\u0002\u0002\u0002ūŮ\u0005\u0004\u0003\u0002ŬŮ\u0005D#\u0002ŭū\u0003\u0002\u0002\u0002ŭŬ\u0003\u0002\u0002\u0002ŮC\u0003\u0002\u0002\u0002ůŰ\u0007\u0003\u0002\u0002Űű\u0005\u0004\u0003\u0002űŲ\u0007\u0006\u0002\u0002Ųų\u0005\u0004\u0003\u0002ųŴ\u0003\u0002\u0002\u0002Ŵŵ\u0007\u0004\u0002\u0002ŵE\u0003\u0002\u0002\u0002ŶŻ\u0005\n\u0006\u0002ŷŸ\u0007\u0006\u0002\u0002Ÿź\u0005\n\u0006\u0002Źŷ\u0003\u0002\u0002\u0002źŽ\u0003\u0002\u0002\u0002ŻŹ\u0003\u0002\u0002\u0002Żż\u0003\u0002\u0002\u0002żG\u0003\u0002\u0002\u0002ŽŻ\u0003\u0002\u0002\u0002žƃ\u0005\n\u0006\u0002ſƀ\u0007\u0006\u0002\u0002ƀƂ\u0005\n\u0006\u0002Ɓſ\u0003\u0002\u0002\u0002Ƃƅ\u0003\u0002\u0002\u0002ƃƁ\u0003\u0002\u0002\u0002ƃƄ\u0003\u0002\u0002\u0002ƄI\u0003\u0002\u0002\u0002ƅƃ\u0003\u0002\u0002\u0002ƆƇ\u0005,\u0017\u0002ƇK\u0003\u0002\u0002\u0002ƈƍ\u0005N(\u0002ƉƊ\u0007\u0006\u0002\u0002Ɗƌ\u0005N(\u0002ƋƉ\u0003\u0002\u0002\u0002ƌƏ\u0003\u0002\u0002\u0002ƍƋ\u0003\u0002\u0002\u0002ƍƎ\u0003\u0002\u0002\u0002ƎM\u0003\u0002\u0002\u0002Əƍ\u0003\u0002\u0002\u0002Ɛƒ\u0005\n\u0006\u0002ƑƓ\t\u0005\u0002\u0002ƒƑ\u0003\u0002\u0002\u0002ƒƓ\u0003\u0002\u0002\u0002ƓƖ\u0003\u0002\u0002\u0002Ɣƕ\u00071\u0002\u0002ƕƗ\t\u0006\u0002\u0002ƖƔ\u0003\u0002\u0002\u0002ƖƗ\u0003\u0002\u0002\u0002ƗO\u0003\u0002\u0002\u0002Ƙƙ\u0007?\u0002\u0002ƙQ\u0003\u0002\u0002\u0002ƚƛ\u0007?\u0002\u0002ƛS\u0003\u0002\u0002\u0002Ɯơ\u0005V,\u0002Ɲƞ\u0007\u0006\u0002\u0002ƞƠ\u0005V,\u0002ƟƝ\u0003\u0002\u0002\u0002Ơƣ\u0003\u0002\u0002\u0002ơƟ\u0003\u0002\u0002\u0002ơƢ\u0003\u0002\u0002\u0002ƢU\u0003\u0002\u0002\u0002ƣơ\u0003\u0002\u0002\u0002Ƥƥ\t\u0007\u0002\u0002ƥW\u0003\u0002\u0002\u0002Ʀƫ\u0005Z.\u0002Ƨƨ\u0007\u0006\u0002\u0002ƨƪ\u0005Z.\u0002ƩƧ\u0003\u0002\u0002\u0002ƪƭ\u0003\u0002\u0002\u0002ƫƩ\u0003\u0002\u0002\u0002ƫƬ\u0003\u0002\u0002\u0002ƬY\u0003\u0002\u0002\u0002ƭƫ\u0003\u0002\u0002\u0002ƮƯ\t\b\u0002\u0002Ư[\u0003\u0002\u0002\u0002.`fmqxz\u0089\u008d\u008f\u0094\u0098\u009c ¤®±·ÀÅÉÍÓÚßèñôĄđęĤĬŁŎŖŠŭŻƃƍƒƖơƫ";
   }

   public ATN getATN() {
      return _ATN;
   }

   public SOQLParser(TokenStream input) {
      super(input);
      this._interp = new ParserATNSimulator(this, _ATN, _decisionToDFA, _sharedContextCache);
   }

   public final KeywordContext keyword() throws RecognitionException {
      KeywordContext _localctx = new KeywordContext(this._ctx, this.getState());
      this.enterRule(_localctx, 0, 0);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(90);
         int _la = this._input.LA(1);
         if (_la != 39 && _la != 44) {
            this._errHandler.recoverInline(this);
         } else {
            if (this._input.LA(1) == -1) {
               this.matchedEOF = true;
            }

            this._errHandler.reportMatch(this);
            this.consume();
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final Id_or_keywordContext id_or_keyword() throws RecognitionException {
      Id_or_keywordContext _localctx = new Id_or_keywordContext(this._ctx, this.getState());
      this.enterRule(_localctx, 2, 1);

      try {
         this.setState(94);
         this._errHandler.sync(this);
         switch (this._input.LA(1)) {
            case 39:
            case 44:
               this.enterOuterAlt(_localctx, 2);
               this.setState(93);
               this.keyword();
               break;
            case 105:
               this.enterOuterAlt(_localctx, 1);
               this.setState(92);
               this.match(105);
               break;
            default:
               throw new NoViableAltException(this);
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final StatementContext statement() throws RecognitionException {
      StatementContext _localctx = new StatementContext(this._ctx, this.getState());
      this.enterRule(_localctx, 4, 2);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(96);
         this.match(14);
         this.setState(98);
         this._errHandler.sync(this);
         int _la = this._input.LA(1);

         do {
            do {
               this.setState(97);
               this.fieldList();
               this.setState(100);
               this._errHandler.sync(this);
               _la = this._input.LA(1);
            } while((_la & -64) == 0 && (1L << _la & 18141941891082L) != 0L);
         } while(_la == 105);

         this.setState(102);
         this.match(16);
         this.setState(103);
         this.objectList();
         this.setState(107);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 21) {
            this.setState(104);
            this.match(21);
            this.setState(105);
            this.match(22);
            this.setState(106);
            this.filterScope();
         }

         this.setState(111);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 23) {
            this.setState(109);
            this.match(23);
            this.setState(110);
            this.conditionExpressions();
         }

         this.setState(120);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 36) {
            this.setState(113);
            this.match(36);
            this.setState(118);
            this._errHandler.sync(this);
            switch (this._input.LA(1)) {
               case 1:
               case 15:
               case 39:
               case 44:
               case 105:
                  this.setState(117);
                  this.fieldExpression();
                  break;
               case 37:
                  this.setState(114);
                  this.match(37);
                  this.setState(115);
                  this.match(38);
                  this.setState(116);
                  this.filteringExpression();
                  break;
               default:
                  throw new NoViableAltException(this);
            }
         }

         this.setState(141);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 39) {
            this.setState(122);
            this.match(39);
            this.setState(123);
            this.match(40);
            this.setState(135);
            this._errHandler.sync(this);
            switch (this._input.LA(1)) {
               case 1:
               case 15:
               case 39:
               case 44:
               case 105:
                  this.setState(124);
                  this.fieldGroupByList();
                  break;
               case 41:
                  this.setState(125);
                  this.match(41);
                  this.setState(126);
                  this.match(1);
                  this.setState(127);
                  this.fieldSubtotalGroupByList();
                  this.setState(128);
                  this.match(2);
                  break;
               case 42:
                  this.setState(130);
                  this.match(42);
                  this.setState(131);
                  this.match(1);
                  this.setState(132);
                  this.fieldSubtotalGroupByList();
                  this.setState(133);
                  this.match(2);
                  break;
               default:
                  throw new NoViableAltException(this);
            }

            this.setState(139);
            this._errHandler.sync(this);
            _la = this._input.LA(1);
            if (_la == 43) {
               this.setState(137);
               this.match(43);
               this.setState(138);
               this.havingConditionExpression();
            }
         }

         this.setState(146);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 44) {
            this.setState(143);
            this.match(44);
            this.setState(144);
            this.match(40);
            this.setState(145);
            this.fieldOrderByList();
         }

         this.setState(150);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 50) {
            this.setState(148);
            this.match(50);
            this.setState(149);
            this.numberOfRowsToReturn();
         }

         this.setState(154);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 51) {
            this.setState(152);
            this.match(51);
            this.setState(153);
            this.numberOfRowsToSkip();
         }

         this.setState(158);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 52) {
            this.setState(156);
            this.match(52);
            this.setState(157);
            this.forClause();
         }

         this.setState(162);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 55) {
            this.setState(160);
            this.match(55);
            this.setState(161);
            this.updateClause();
         }

         this.setState(164);
         this.match(-1);
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldListContext fieldList() throws RecognitionException {
      FieldListContext _localctx = new FieldListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 6, 3);

      try {
         this.setState(175);
         this._errHandler.sync(this);
         switch (this._input.LA(1)) {
            case 1:
            case 15:
            case 39:
            case 44:
            case 105:
               this.enterOuterAlt(_localctx, 2);
               this.setState(167);
               this.fieldElement();
               this.setState(172);
               this._errHandler.sync(this);

               for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
                  this.setState(168);
                  this.match(4);
                  this.setState(169);
                  this.fieldElement();
                  this.setState(174);
                  this._errHandler.sync(this);
               }

               return _localctx;
            case 3:
               this.enterOuterAlt(_localctx, 1);
               this.setState(166);
               this.match(3);
               break;
            default:
               throw new NoViableAltException(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldElementContext fieldElement() throws RecognitionException {
      FieldElementContext _localctx = new FieldElementContext(this._ctx, this.getState());
      this.enterRule(_localctx, 8, 4);

      try {
         this.setState(181);
         this._errHandler.sync(this);
         switch (((ParserATNSimulator)this.getInterpreter()).adaptivePredict(this._input, 16, this._ctx)) {
            case 1:
               this.enterOuterAlt(_localctx, 1);
               this.setState(177);
               this.subquery();
               break;
            case 2:
               this.enterOuterAlt(_localctx, 2);
               this.setState(178);
               this.fieldName();
               break;
            case 3:
               this.enterOuterAlt(_localctx, 3);
               this.setState(179);
               this.functionCall();
               break;
            case 4:
               this.enterOuterAlt(_localctx, 4);
               this.setState(180);
               this.typeOfClause();
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final SubqueryContext subquery() throws RecognitionException {
      SubqueryContext _localctx = new SubqueryContext(this._ctx, this.getState());
      this.enterRule(_localctx, 10, 5);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(183);
         this.match(1);
         this.setState(184);
         this.match(14);
         this.setState(185);
         this.fieldList();
         this.setState(186);
         this.match(16);
         this.setState(187);
         this.objectList();
         this.setState(190);
         this._errHandler.sync(this);
         int _la = this._input.LA(1);
         if (_la == 23) {
            this.setState(188);
            this.match(23);
            this.setState(189);
            this.conditionExpressions();
         }

         this.setState(195);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 44) {
            this.setState(192);
            this.match(44);
            this.setState(193);
            this.match(40);
            this.setState(194);
            this.fieldOrderByList();
         }

         this.setState(199);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 50) {
            this.setState(197);
            this.match(50);
            this.setState(198);
            this.numberOfRowsToReturn();
         }

         this.setState(203);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 51) {
            this.setState(201);
            this.match(51);
            this.setState(202);
            this.numberOfRowsToSkip();
         }

         this.setState(205);
         this.match(2);
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldNameContext fieldName() throws RecognitionException {
      FieldNameContext _localctx = new FieldNameContext(this._ctx, this.getState());
      this.enterRule(_localctx, 12, 6);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(207);
         this.field();
         this.setState(209);
         this._errHandler.sync(this);
         switch (((ParserATNSimulator)this.getInterpreter()).adaptivePredict(this._input, 21, this._ctx)) {
            case 1:
               this.setState(208);
               this.alias();
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldContext field() throws RecognitionException {
      FieldContext _localctx = new FieldContext(this._ctx, this.getState());
      this.enterRule(_localctx, 14, 7);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(211);
         this.id_or_keyword();
         this.setState(216);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 5; _la = this._input.LA(1)) {
            this.setState(212);
            this.match(5);
            this.setState(213);
            this.id_or_keyword();
            this.setState(218);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FunctionCallContext functionCall() throws RecognitionException {
      FunctionCallContext _localctx = new FunctionCallContext(this._ctx, this.getState());
      this.enterRule(_localctx, 16, 8);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(219);
         this.function();
         this.setState(221);
         this._errHandler.sync(this);
         switch (((ParserATNSimulator)this.getInterpreter()).adaptivePredict(this._input, 23, this._ctx)) {
            case 1:
               this.setState(220);
               this.alias();
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final AliasContext alias() throws RecognitionException {
      AliasContext _localctx = new AliasContext(this._ctx, this.getState());
      this.enterRule(_localctx, 18, 9);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(223);
         this.id_or_keyword();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FunctionNameContext functionName() throws RecognitionException {
      FunctionNameContext _localctx = new FunctionNameContext(this._ctx, this.getState());
      this.enterRule(_localctx, 20, 10);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(225);
         this.id_or_keyword();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FunctionContext function() throws RecognitionException {
      FunctionContext _localctx = new FunctionContext(this._ctx, this.getState());
      this.enterRule(_localctx, 22, 11);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(227);
         this.functionName();
         this.setState(228);
         this.match(1);
         this.setState(230);
         this._errHandler.sync(this);
         int _la = this._input.LA(1);
         if ((_la & -64) == 0 && (1L << _la & 18141941891074L) != 0L || _la == 105) {
            this.setState(229);
            this.fieldElement();
         }

         this.setState(232);
         this.match(2);
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final TypeOfClauseContext typeOfClause() throws RecognitionException {
      TypeOfClauseContext _localctx = new TypeOfClauseContext(this._ctx, this.getState());
      this.enterRule(_localctx, 24, 12);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(234);
         this.match(15);
         this.setState(235);
         this.typeOfField();
         this.setState(237);
         this._errHandler.sync(this);
         int _la = this._input.LA(1);

         do {
            this.setState(236);
            this.whenThenClause();
            this.setState(239);
            this._errHandler.sync(this);
            _la = this._input.LA(1);
         } while(_la == 17);

         this.setState(242);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 19) {
            this.setState(241);
            this.elseClause();
         }

         this.setState(244);
         this.match(20);
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final TypeOfFieldContext typeOfField() throws RecognitionException {
      TypeOfFieldContext _localctx = new TypeOfFieldContext(this._ctx, this.getState());
      this.enterRule(_localctx, 26, 13);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(246);
         this.id_or_keyword();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final WhenThenClauseContext whenThenClause() throws RecognitionException {
      WhenThenClauseContext _localctx = new WhenThenClauseContext(this._ctx, this.getState());
      this.enterRule(_localctx, 28, 14);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(248);
         this.match(17);
         this.setState(249);
         this.whenObjectType();
         this.setState(250);
         this.match(18);
         this.setState(251);
         this.whenFieldList();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final WhenFieldListContext whenFieldList() throws RecognitionException {
      WhenFieldListContext _localctx = new WhenFieldListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 30, 15);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(253);
         this.fieldName();
         this.setState(258);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(254);
            this.match(4);
            this.setState(255);
            this.fieldName();
            this.setState(260);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final WhenObjectTypeContext whenObjectType() throws RecognitionException {
      WhenObjectTypeContext _localctx = new WhenObjectTypeContext(this._ctx, this.getState());
      this.enterRule(_localctx, 32, 16);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(261);
         this.id_or_keyword();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ElseClauseContext elseClause() throws RecognitionException {
      ElseClauseContext _localctx = new ElseClauseContext(this._ctx, this.getState());
      this.enterRule(_localctx, 34, 17);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(263);
         this.match(19);
         this.setState(264);
         this.whenFieldList();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ObjectListContext objectList() throws RecognitionException {
      ObjectListContext _localctx = new ObjectListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 36, 18);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(266);
         this.objectType();
         this.setState(271);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(267);
            this.match(4);
            this.setState(268);
            this.objectType();
            this.setState(273);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ObjectTypeContext objectType() throws RecognitionException {
      ObjectTypeContext _localctx = new ObjectTypeContext(this._ctx, this.getState());
      this.enterRule(_localctx, 38, 19);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(274);
         this.id_or_keyword();
         this.setState(279);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 5; _la = this._input.LA(1)) {
            this.setState(275);
            this.match(5);
            this.setState(276);
            this.id_or_keyword();
            this.setState(281);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FilterScopeContext filterScope() throws RecognitionException {
      FilterScopeContext _localctx = new FilterScopeContext(this._ctx, this.getState());
      this.enterRule(_localctx, 40, 20);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(282);
         this.id_or_keyword();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ConditionExpressionsContext conditionExpressions() throws RecognitionException {
      ConditionExpressionsContext _localctx = new ConditionExpressionsContext(this._ctx, this.getState());
      this.enterRule(_localctx, 42, 21);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(284);
         this.conditionExpression();
         this.setState(290);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); (_la & -64) == 0 && (1L << _la & 3288334336L) != 0L; _la = this._input.LA(1)) {
            this.setState(285);
            this.logicalOperator();
            this.setState(286);
            this.conditionExpression();
            this.setState(292);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ConditionExpressionContext conditionExpression() throws RecognitionException {
      ConditionExpressionContext _localctx = new ConditionExpressionContext(this._ctx, this.getState());
      this.enterRule(_localctx, 44, 22);

      try {
         this.setState(298);
         this._errHandler.sync(this);
         switch (((ParserATNSimulator)this.getInterpreter()).adaptivePredict(this._input, 31, this._ctx)) {
            case 1:
               this.enterOuterAlt(_localctx, 1);
               this.setState(293);
               this.match(1);
               this.setState(294);
               this.conditionExpressions();
               this.setState(295);
               this.match(2);
               break;
            case 2:
               this.enterOuterAlt(_localctx, 2);
               this.setState(297);
               this.fieldExpression();
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldExpressionContext fieldExpression() throws RecognitionException {
      FieldExpressionContext _localctx = new FieldExpressionContext(this._ctx, this.getState());
      this.enterRule(_localctx, 46, 23);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(300);
         this.fieldElement();
         this.setState(301);
         this.comparisonOperator();
         this.setState(302);
         this.value();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final LogicalOperatorContext logicalOperator() throws RecognitionException {
      LogicalOperatorContext _localctx = new LogicalOperatorContext(this._ctx, this.getState());
      this.enterRule(_localctx, 48, 24);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(304);
         int _la = this._input.LA(1);
         if ((_la & -64) == 0 && (1L << _la & 3288334336L) != 0L) {
            if (this._input.LA(1) == -1) {
               this.matchedEOF = true;
            }

            this._errHandler.reportMatch(this);
            this.consume();
         } else {
            this._errHandler.recoverInline(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ComparisonOperatorContext comparisonOperator() throws RecognitionException {
      ComparisonOperatorContext _localctx = new ComparisonOperatorContext(this._ctx, this.getState());
      this.enterRule(_localctx, 50, 25);

      try {
         this.setState(319);
         this._errHandler.sync(this);
         switch (this._input.LA(1)) {
            case 6:
               this.enterOuterAlt(_localctx, 1);
               this.setState(306);
               this.match(6);
               break;
            case 7:
               this.enterOuterAlt(_localctx, 2);
               this.setState(307);
               this.match(7);
               break;
            case 8:
               this.enterOuterAlt(_localctx, 3);
               this.setState(308);
               this.match(8);
               break;
            case 9:
               this.enterOuterAlt(_localctx, 4);
               this.setState(309);
               this.match(9);
               break;
            case 10:
               this.enterOuterAlt(_localctx, 5);
               this.setState(310);
               this.match(10);
               break;
            case 11:
               this.enterOuterAlt(_localctx, 6);
               this.setState(311);
               this.match(11);
               break;
            case 12:
               this.enterOuterAlt(_localctx, 7);
               this.setState(312);
               this.match(12);
               break;
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            default:
               throw new NoViableAltException(this);
            case 24:
               this.enterOuterAlt(_localctx, 8);
               this.setState(313);
               this.match(24);
               break;
            case 25:
               this.enterOuterAlt(_localctx, 9);
               this.setState(314);
               this.match(25);
               break;
            case 26:
               this.enterOuterAlt(_localctx, 10);
               this.setState(315);
               this.match(26);
               this.setState(316);
               this.match(25);
               break;
            case 27:
               this.enterOuterAlt(_localctx, 11);
               this.setState(317);
               this.match(27);
               break;
            case 28:
               this.enterOuterAlt(_localctx, 12);
               this.setState(318);
               this.match(28);
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ValueContext value() throws RecognitionException {
      ValueContext _localctx = new ValueContext(this._ctx, this.getState());
      this.enterRule(_localctx, 52, 26);

      try {
         this.setState(332);
         this._errHandler.sync(this);
         switch (((ParserATNSimulator)this.getInterpreter()).adaptivePredict(this._input, 33, this._ctx)) {
            case 1:
               this.enterOuterAlt(_localctx, 1);
               this.setState(321);
               this.match(60);
               break;
            case 2:
               this.enterOuterAlt(_localctx, 2);
               this.setState(322);
               this.match(61);
               break;
            case 3:
               this.enterOuterAlt(_localctx, 3);
               this.setState(323);
               this.match(62);
               break;
            case 4:
               this.enterOuterAlt(_localctx, 4);
               this.setState(324);
               this.match(103);
               break;
            case 5:
               this.enterOuterAlt(_localctx, 5);
               this.setState(325);
               this.match(29);
               break;
            case 6:
               this.enterOuterAlt(_localctx, 6);
               this.setState(326);
               this.set();
               break;
            case 7:
               this.enterOuterAlt(_localctx, 7);
               this.setState(327);
               this.subquery();
               break;
            case 8:
               this.enterOuterAlt(_localctx, 8);
               this.setState(328);
               this.match(58);
               break;
            case 9:
               this.enterOuterAlt(_localctx, 9);
               this.setState(329);
               this.match(59);
               break;
            case 10:
               this.enterOuterAlt(_localctx, 10);
               this.setState(330);
               this.id_or_keyword();
               break;
            case 11:
               this.enterOuterAlt(_localctx, 11);
               this.setState(331);
               this.match(104);
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final SetContext set() throws RecognitionException {
      SetContext _localctx = new SetContext(this._ctx, this.getState());
      this.enterRule(_localctx, 54, 27);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(334);
         this.match(1);
         this.setState(335);
         this.value();
         this.setState(340);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(336);
            this.match(4);
            this.setState(337);
            this.value();
            this.setState(342);
            this._errHandler.sync(this);
         }

         this.setState(343);
         this.match(2);
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FilteringExpressionContext filteringExpression() throws RecognitionException {
      FilteringExpressionContext _localctx = new FilteringExpressionContext(this._ctx, this.getState());
      this.enterRule(_localctx, 56, 28);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(345);
         this.dataCategorySelection();
         this.setState(350);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 30; _la = this._input.LA(1)) {
            this.setState(346);
            this.match(30);
            this.setState(347);
            this.dataCategorySelection();
            this.setState(352);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final DataCategorySelectionContext dataCategorySelection() throws RecognitionException {
      DataCategorySelectionContext _localctx = new DataCategorySelectionContext(this._ctx, this.getState());
      this.enterRule(_localctx, 58, 29);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(353);
         this.dataCategoryGroupName();
         this.setState(354);
         this.filteringSelector();
         this.setState(355);
         this.dataCategoryName();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final DataCategoryGroupNameContext dataCategoryGroupName() throws RecognitionException {
      DataCategoryGroupNameContext _localctx = new DataCategoryGroupNameContext(this._ctx, this.getState());
      this.enterRule(_localctx, 60, 30);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(357);
         this.id_or_keyword();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FilteringSelectorContext filteringSelector() throws RecognitionException {
      FilteringSelectorContext _localctx = new FilteringSelectorContext(this._ctx, this.getState());
      this.enterRule(_localctx, 62, 31);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(359);
         int _la = this._input.LA(1);
         if ((_la & -64) == 0 && (1L << _la & 64424509440L) != 0L) {
            if (this._input.LA(1) == -1) {
               this.matchedEOF = true;
            }

            this._errHandler.reportMatch(this);
            this.consume();
         } else {
            this._errHandler.recoverInline(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final DataCategoryNameContext dataCategoryName() throws RecognitionException {
      DataCategoryNameContext _localctx = new DataCategoryNameContext(this._ctx, this.getState());
      this.enterRule(_localctx, 64, 32);

      try {
         this.setState(363);
         this._errHandler.sync(this);
         switch (this._input.LA(1)) {
            case 1:
               this.enterOuterAlt(_localctx, 2);
               this.setState(362);
               this.dataCategoryList();
               break;
            case 39:
            case 44:
            case 105:
               this.enterOuterAlt(_localctx, 1);
               this.setState(361);
               this.id_or_keyword();
               break;
            default:
               throw new NoViableAltException(this);
         }
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final DataCategoryListContext dataCategoryList() throws RecognitionException {
      DataCategoryListContext _localctx = new DataCategoryListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 66, 33);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(365);
         this.match(1);
         this.setState(366);
         this.id_or_keyword();
         this.setState(367);
         this.match(4);
         this.setState(368);
         this.id_or_keyword();
         this.setState(370);
         this.match(2);
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldGroupByListContext fieldGroupByList() throws RecognitionException {
      FieldGroupByListContext _localctx = new FieldGroupByListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 68, 34);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(372);
         this.fieldElement();
         this.setState(377);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(373);
            this.match(4);
            this.setState(374);
            this.fieldElement();
            this.setState(379);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldSubtotalGroupByListContext fieldSubtotalGroupByList() throws RecognitionException {
      FieldSubtotalGroupByListContext _localctx = new FieldSubtotalGroupByListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 70, 35);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(380);
         this.fieldElement();
         this.setState(385);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(381);
            this.match(4);
            this.setState(382);
            this.fieldElement();
            this.setState(387);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final HavingConditionExpressionContext havingConditionExpression() throws RecognitionException {
      HavingConditionExpressionContext _localctx = new HavingConditionExpressionContext(this._ctx, this.getState());
      this.enterRule(_localctx, 72, 36);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(388);
         this.conditionExpressions();
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldOrderByListContext fieldOrderByList() throws RecognitionException {
      FieldOrderByListContext _localctx = new FieldOrderByListContext(this._ctx, this.getState());
      this.enterRule(_localctx, 74, 37);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(390);
         this.fieldOrderByElement();
         this.setState(395);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(391);
            this.match(4);
            this.setState(392);
            this.fieldOrderByElement();
            this.setState(397);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final FieldOrderByElementContext fieldOrderByElement() throws RecognitionException {
      FieldOrderByElementContext _localctx = new FieldOrderByElementContext(this._ctx, this.getState());
      this.enterRule(_localctx, 76, 38);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(398);
         this.fieldElement();
         this.setState(400);
         this._errHandler.sync(this);
         int _la = this._input.LA(1);
         if (_la == 45 || _la == 46) {
            this.setState(399);
            _la = this._input.LA(1);
            if (_la != 45 && _la != 46) {
               this._errHandler.recoverInline(this);
            } else {
               if (this._input.LA(1) == -1) {
                  this.matchedEOF = true;
               }

               this._errHandler.reportMatch(this);
               this.consume();
            }
         }

         this.setState(404);
         this._errHandler.sync(this);
         _la = this._input.LA(1);
         if (_la == 47) {
            this.setState(402);
            this.match(47);
            this.setState(403);
            _la = this._input.LA(1);
            if (_la != 48 && _la != 49) {
               this._errHandler.recoverInline(this);
            } else {
               if (this._input.LA(1) == -1) {
                  this.matchedEOF = true;
               }

               this._errHandler.reportMatch(this);
               this.consume();
            }
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final NumberOfRowsToReturnContext numberOfRowsToReturn() throws RecognitionException {
      NumberOfRowsToReturnContext _localctx = new NumberOfRowsToReturnContext(this._ctx, this.getState());
      this.enterRule(_localctx, 78, 39);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(406);
         this.match(61);
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final NumberOfRowsToSkipContext numberOfRowsToSkip() throws RecognitionException {
      NumberOfRowsToSkipContext _localctx = new NumberOfRowsToSkipContext(this._ctx, this.getState());
      this.enterRule(_localctx, 80, 40);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(408);
         this.match(61);
      } catch (RecognitionException var6) {
         _localctx.exception = var6;
         this._errHandler.reportError(this, var6);
         this._errHandler.recover(this, var6);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ForClauseContext forClause() throws RecognitionException {
      ForClauseContext _localctx = new ForClauseContext(this._ctx, this.getState());
      this.enterRule(_localctx, 82, 41);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(410);
         this.forElement();
         this.setState(415);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(411);
            this.match(4);
            this.setState(412);
            this.forElement();
            this.setState(417);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final ForElementContext forElement() throws RecognitionException {
      ForElementContext _localctx = new ForElementContext(this._ctx, this.getState());
      this.enterRule(_localctx, 84, 42);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(418);
         int _la = this._input.LA(1);
         if ((_la & -64) == 0 && (1L << _la & 63050394783186944L) != 0L) {
            if (this._input.LA(1) == -1) {
               this.matchedEOF = true;
            }

            this._errHandler.reportMatch(this);
            this.consume();
         } else {
            this._errHandler.recoverInline(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final UpdateClauseContext updateClause() throws RecognitionException {
      UpdateClauseContext _localctx = new UpdateClauseContext(this._ctx, this.getState());
      this.enterRule(_localctx, 86, 43);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(420);
         this.updateElement();
         this.setState(425);
         this._errHandler.sync(this);

         for(int _la = this._input.LA(1); _la == 4; _la = this._input.LA(1)) {
            this.setState(421);
            this.match(4);
            this.setState(422);
            this.updateElement();
            this.setState(427);
            this._errHandler.sync(this);
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   public final UpdateElementContext updateElement() throws RecognitionException {
      UpdateElementContext _localctx = new UpdateElementContext(this._ctx, this.getState());
      this.enterRule(_localctx, 88, 44);

      try {
         this.enterOuterAlt(_localctx, 1);
         this.setState(428);
         int _la = this._input.LA(1);
         if (_la != 56 && _la != 57) {
            this._errHandler.recoverInline(this);
         } else {
            if (this._input.LA(1) == -1) {
               this.matchedEOF = true;
            }

            this._errHandler.reportMatch(this);
            this.consume();
         }
      } catch (RecognitionException var7) {
         _localctx.exception = var7;
         this._errHandler.reportError(this, var7);
         this._errHandler.recover(this, var7);
      } finally {
         this.exitRule();
      }

      return _localctx;
   }

   static {
      RuntimeMetaData.checkVersion("4.9.3", "4.9.3");
      _sharedContextCache = new PredictionContextCache();
      ruleNames = makeRuleNames();
      _LITERAL_NAMES = makeLiteralNames();
      _SYMBOLIC_NAMES = makeSymbolicNames();
      VOCABULARY = new VocabularyImpl(_LITERAL_NAMES, _SYMBOLIC_NAMES);
      tokenNames = new String[_SYMBOLIC_NAMES.length];

      int i;
      for(i = 0; i < tokenNames.length; ++i) {
         tokenNames[i] = VOCABULARY.getLiteralName(i);
         if (tokenNames[i] == null) {
            tokenNames[i] = VOCABULARY.getSymbolicName(i);
         }

         if (tokenNames[i] == null) {
            tokenNames[i] = "<INVALID>";
         }
      }

      _ATN = (new ATNDeserializer()).deserialize("\u0003悋Ꜫ脳맭䅼㯧瞆奤\u0003kƱ\u0004\u0002\t\u0002\u0004\u0003\t\u0003\u0004\u0004\t\u0004\u0004\u0005\t\u0005\u0004\u0006\t\u0006\u0004\u0007\t\u0007\u0004\b\t\b\u0004\t\t\t\u0004\n\t\n\u0004\u000b\t\u000b\u0004\f\t\f\u0004\r\t\r\u0004\u000e\t\u000e\u0004\u000f\t\u000f\u0004\u0010\t\u0010\u0004\u0011\t\u0011\u0004\u0012\t\u0012\u0004\u0013\t\u0013\u0004\u0014\t\u0014\u0004\u0015\t\u0015\u0004\u0016\t\u0016\u0004\u0017\t\u0017\u0004\u0018\t\u0018\u0004\u0019\t\u0019\u0004\u001a\t\u001a\u0004\u001b\t\u001b\u0004\u001c\t\u001c\u0004\u001d\t\u001d\u0004\u001e\t\u001e\u0004\u001f\t\u001f\u0004 \t \u0004!\t!\u0004\"\t\"\u0004#\t#\u0004$\t$\u0004%\t%\u0004&\t&\u0004'\t'\u0004(\t(\u0004)\t)\u0004*\t*\u0004+\t+\u0004,\t,\u0004-\t-\u0004.\t.\u0003\u0002\u0003\u0002\u0003\u0003\u0003\u0003\u0005\u0003a\n\u0003\u0003\u0004\u0003\u0004\u0006\u0004e\n\u0004\r\u0004\u000e\u0004f\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004n\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004r\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004y\n\u0004\u0005\u0004{\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u008a\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u008e\n\u0004\u0005\u0004\u0090\n\u0004\u0003\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u0095\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u0099\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004\u009d\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004¡\n\u0004\u0003\u0004\u0003\u0004\u0005\u0004¥\n\u0004\u0003\u0004\u0003\u0004\u0003\u0005\u0003\u0005\u0003\u0005\u0003\u0005\u0007\u0005\u00ad\n\u0005\f\u0005\u000e\u0005°\u000b\u0005\u0005\u0005²\n\u0005\u0003\u0006\u0003\u0006\u0003\u0006\u0003\u0006\u0005\u0006¸\n\u0006\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0005\u0007Á\n\u0007\u0003\u0007\u0003\u0007\u0003\u0007\u0005\u0007Æ\n\u0007\u0003\u0007\u0003\u0007\u0005\u0007Ê\n\u0007\u0003\u0007\u0003\u0007\u0005\u0007Î\n\u0007\u0003\u0007\u0003\u0007\u0003\b\u0003\b\u0005\bÔ\n\b\u0003\t\u0003\t\u0003\t\u0007\tÙ\n\t\f\t\u000e\tÜ\u000b\t\u0003\n\u0003\n\u0005\nà\n\n\u0003\u000b\u0003\u000b\u0003\f\u0003\f\u0003\r\u0003\r\u0003\r\u0005\ré\n\r\u0003\r\u0003\r\u0003\u000e\u0003\u000e\u0003\u000e\u0006\u000eð\n\u000e\r\u000e\u000e\u000eñ\u0003\u000e\u0005\u000eõ\n\u000e\u0003\u000e\u0003\u000e\u0003\u000f\u0003\u000f\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0010\u0003\u0011\u0003\u0011\u0003\u0011\u0007\u0011ă\n\u0011\f\u0011\u000e\u0011Ć\u000b\u0011\u0003\u0012\u0003\u0012\u0003\u0013\u0003\u0013\u0003\u0013\u0003\u0014\u0003\u0014\u0003\u0014\u0007\u0014Đ\n\u0014\f\u0014\u000e\u0014ē\u000b\u0014\u0003\u0015\u0003\u0015\u0003\u0015\u0007\u0015Ę\n\u0015\f\u0015\u000e\u0015ě\u000b\u0015\u0003\u0016\u0003\u0016\u0003\u0017\u0003\u0017\u0003\u0017\u0003\u0017\u0007\u0017ģ\n\u0017\f\u0017\u000e\u0017Ħ\u000b\u0017\u0003\u0018\u0003\u0018\u0003\u0018\u0003\u0018\u0003\u0018\u0005\u0018ĭ\n\u0018\u0003\u0019\u0003\u0019\u0003\u0019\u0003\u0019\u0003\u001a\u0003\u001a\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0003\u001b\u0005\u001bł\n\u001b\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0003\u001c\u0005\u001cŏ\n\u001c\u0003\u001d\u0003\u001d\u0003\u001d\u0003\u001d\u0007\u001dŕ\n\u001d\f\u001d\u000e\u001dŘ\u000b\u001d\u0003\u001d\u0003\u001d\u0003\u001e\u0003\u001e\u0003\u001e\u0007\u001eş\n\u001e\f\u001e\u000e\u001eŢ\u000b\u001e\u0003\u001f\u0003\u001f\u0003\u001f\u0003\u001f\u0003 \u0003 \u0003!\u0003!\u0003\"\u0003\"\u0005\"Ů\n\"\u0003#\u0003#\u0003#\u0003#\u0003#\u0003#\u0003#\u0003$\u0003$\u0003$\u0007$ź\n$\f$\u000e$Ž\u000b$\u0003%\u0003%\u0003%\u0007%Ƃ\n%\f%\u000e%ƅ\u000b%\u0003&\u0003&\u0003'\u0003'\u0003'\u0007'ƌ\n'\f'\u000e'Ə\u000b'\u0003(\u0003(\u0005(Ɠ\n(\u0003(\u0003(\u0005(Ɨ\n(\u0003)\u0003)\u0003*\u0003*\u0003+\u0003+\u0003+\u0007+Ơ\n+\f+\u000e+ƣ\u000b+\u0003,\u0003,\u0003-\u0003-\u0003-\u0007-ƪ\n-\f-\u000e-ƭ\u000b-\u0003.\u0003.\u0003.\u0002\u0002/\u0002\u0004\u0006\b\n\f\u000e\u0010\u0012\u0014\u0016\u0018\u001a\u001c\u001e \"$&(*,.02468:<>@BDFHJLNPRTVXZ\u0002\t\u0004\u0002))..\u0004\u0002\u001c\u001c !\u0003\u0002\"%\u0003\u0002/0\u0003\u000223\u0003\u000279\u0003\u0002:;\u0002ǅ\u0002\\\u0003\u0002\u0002\u0002\u0004`\u0003\u0002\u0002\u0002\u0006b\u0003\u0002\u0002\u0002\b±\u0003\u0002\u0002\u0002\n·\u0003\u0002\u0002\u0002\f¹\u0003\u0002\u0002\u0002\u000eÑ\u0003\u0002\u0002\u0002\u0010Õ\u0003\u0002\u0002\u0002\u0012Ý\u0003\u0002\u0002\u0002\u0014á\u0003\u0002\u0002\u0002\u0016ã\u0003\u0002\u0002\u0002\u0018å\u0003\u0002\u0002\u0002\u001aì\u0003\u0002\u0002\u0002\u001cø\u0003\u0002\u0002\u0002\u001eú\u0003\u0002\u0002\u0002 ÿ\u0003\u0002\u0002\u0002\"ć\u0003\u0002\u0002\u0002$ĉ\u0003\u0002\u0002\u0002&Č\u0003\u0002\u0002\u0002(Ĕ\u0003\u0002\u0002\u0002*Ĝ\u0003\u0002\u0002\u0002,Ğ\u0003\u0002\u0002\u0002.Ĭ\u0003\u0002\u0002\u00020Į\u0003\u0002\u0002\u00022Ĳ\u0003\u0002\u0002\u00024Ł\u0003\u0002\u0002\u00026Ŏ\u0003\u0002\u0002\u00028Ő\u0003\u0002\u0002\u0002:ś\u0003\u0002\u0002\u0002<ţ\u0003\u0002\u0002\u0002>ŧ\u0003\u0002\u0002\u0002@ũ\u0003\u0002\u0002\u0002Bŭ\u0003\u0002\u0002\u0002Dů\u0003\u0002\u0002\u0002FŶ\u0003\u0002\u0002\u0002Hž\u0003\u0002\u0002\u0002JƆ\u0003\u0002\u0002\u0002Lƈ\u0003\u0002\u0002\u0002NƐ\u0003\u0002\u0002\u0002PƘ\u0003\u0002\u0002\u0002Rƚ\u0003\u0002\u0002\u0002TƜ\u0003\u0002\u0002\u0002VƤ\u0003\u0002\u0002\u0002XƦ\u0003\u0002\u0002\u0002ZƮ\u0003\u0002\u0002\u0002\\]\t\u0002\u0002\u0002]\u0003\u0003\u0002\u0002\u0002^a\u0007k\u0002\u0002_a\u0005\u0002\u0002\u0002`^\u0003\u0002\u0002\u0002`_\u0003\u0002\u0002\u0002a\u0005\u0003\u0002\u0002\u0002bd\u0007\u0010\u0002\u0002ce\u0005\b\u0005\u0002dc\u0003\u0002\u0002\u0002ef\u0003\u0002\u0002\u0002fd\u0003\u0002\u0002\u0002fg\u0003\u0002\u0002\u0002gh\u0003\u0002\u0002\u0002hi\u0007\u0012\u0002\u0002im\u0005&\u0014\u0002jk\u0007\u0017\u0002\u0002kl\u0007\u0018\u0002\u0002ln\u0005*\u0016\u0002mj\u0003\u0002\u0002\u0002mn\u0003\u0002\u0002\u0002nq\u0003\u0002\u0002\u0002op\u0007\u0019\u0002\u0002pr\u0005,\u0017\u0002qo\u0003\u0002\u0002\u0002qr\u0003\u0002\u0002\u0002rz\u0003\u0002\u0002\u0002sx\u0007&\u0002\u0002tu\u0007'\u0002\u0002uv\u0007(\u0002\u0002vy\u0005:\u001e\u0002wy\u00050\u0019\u0002xt\u0003\u0002\u0002\u0002xw\u0003\u0002\u0002\u0002y{\u0003\u0002\u0002\u0002zs\u0003\u0002\u0002\u0002z{\u0003\u0002\u0002\u0002{\u008f\u0003\u0002\u0002\u0002|}\u0007)\u0002\u0002}\u0089\u0007*\u0002\u0002~\u008a\u0005F$\u0002\u007f\u0080\u0007+\u0002\u0002\u0080\u0081\u0007\u0003\u0002\u0002\u0081\u0082\u0005H%\u0002\u0082\u0083\u0007\u0004\u0002\u0002\u0083\u008a\u0003\u0002\u0002\u0002\u0084\u0085\u0007,\u0002\u0002\u0085\u0086\u0007\u0003\u0002\u0002\u0086\u0087\u0005H%\u0002\u0087\u0088\u0007\u0004\u0002\u0002\u0088\u008a\u0003\u0002\u0002\u0002\u0089~\u0003\u0002\u0002\u0002\u0089\u007f\u0003\u0002\u0002\u0002\u0089\u0084\u0003\u0002\u0002\u0002\u008a\u008d\u0003\u0002\u0002\u0002\u008b\u008c\u0007-\u0002\u0002\u008c\u008e\u0005J&\u0002\u008d\u008b\u0003\u0002\u0002\u0002\u008d\u008e\u0003\u0002\u0002\u0002\u008e\u0090\u0003\u0002\u0002\u0002\u008f|\u0003\u0002\u0002\u0002\u008f\u0090\u0003\u0002\u0002\u0002\u0090\u0094\u0003\u0002\u0002\u0002\u0091\u0092\u0007.\u0002\u0002\u0092\u0093\u0007*\u0002\u0002\u0093\u0095\u0005L'\u0002\u0094\u0091\u0003\u0002\u0002\u0002\u0094\u0095\u0003\u0002\u0002\u0002\u0095\u0098\u0003\u0002\u0002\u0002\u0096\u0097\u00074\u0002\u0002\u0097\u0099\u0005P)\u0002\u0098\u0096\u0003\u0002\u0002\u0002\u0098\u0099\u0003\u0002\u0002\u0002\u0099\u009c\u0003\u0002\u0002\u0002\u009a\u009b\u00075\u0002\u0002\u009b\u009d\u0005R*\u0002\u009c\u009a\u0003\u0002\u0002\u0002\u009c\u009d\u0003\u0002\u0002\u0002\u009d \u0003\u0002\u0002\u0002\u009e\u009f\u00076\u0002\u0002\u009f¡\u0005T+\u0002 \u009e\u0003\u0002\u0002\u0002 ¡\u0003\u0002\u0002\u0002¡¤\u0003\u0002\u0002\u0002¢£\u00079\u0002\u0002£¥\u0005X-\u0002¤¢\u0003\u0002\u0002\u0002¤¥\u0003\u0002\u0002\u0002¥¦\u0003\u0002\u0002\u0002¦§\u0007\u0002\u0002\u0003§\u0007\u0003\u0002\u0002\u0002¨²\u0007\u0005\u0002\u0002©®\u0005\n\u0006\u0002ª«\u0007\u0006\u0002\u0002«\u00ad\u0005\n\u0006\u0002¬ª\u0003\u0002\u0002\u0002\u00ad°\u0003\u0002\u0002\u0002®¬\u0003\u0002\u0002\u0002®¯\u0003\u0002\u0002\u0002¯²\u0003\u0002\u0002\u0002°®\u0003\u0002\u0002\u0002±¨\u0003\u0002\u0002\u0002±©\u0003\u0002\u0002\u0002²\t\u0003\u0002\u0002\u0002³¸\u0005\f\u0007\u0002´¸\u0005\u000e\b\u0002µ¸\u0005\u0012\n\u0002¶¸\u0005\u001a\u000e\u0002·³\u0003\u0002\u0002\u0002·´\u0003\u0002\u0002\u0002·µ\u0003\u0002\u0002\u0002·¶\u0003\u0002\u0002\u0002¸\u000b\u0003\u0002\u0002\u0002¹º\u0007\u0003\u0002\u0002º»\u0007\u0010\u0002\u0002»¼\u0005\b\u0005\u0002¼½\u0007\u0012\u0002\u0002½À\u0005&\u0014\u0002¾¿\u0007\u0019\u0002\u0002¿Á\u0005,\u0017\u0002À¾\u0003\u0002\u0002\u0002ÀÁ\u0003\u0002\u0002\u0002ÁÅ\u0003\u0002\u0002\u0002ÂÃ\u0007.\u0002\u0002ÃÄ\u0007*\u0002\u0002ÄÆ\u0005L'\u0002ÅÂ\u0003\u0002\u0002\u0002ÅÆ\u0003\u0002\u0002\u0002ÆÉ\u0003\u0002\u0002\u0002ÇÈ\u00074\u0002\u0002ÈÊ\u0005P)\u0002ÉÇ\u0003\u0002\u0002\u0002ÉÊ\u0003\u0002\u0002\u0002ÊÍ\u0003\u0002\u0002\u0002ËÌ\u00075\u0002\u0002ÌÎ\u0005R*\u0002ÍË\u0003\u0002\u0002\u0002ÍÎ\u0003\u0002\u0002\u0002ÎÏ\u0003\u0002\u0002\u0002ÏÐ\u0007\u0004\u0002\u0002Ð\r\u0003\u0002\u0002\u0002ÑÓ\u0005\u0010\t\u0002ÒÔ\u0005\u0014\u000b\u0002ÓÒ\u0003\u0002\u0002\u0002ÓÔ\u0003\u0002\u0002\u0002Ô\u000f\u0003\u0002\u0002\u0002ÕÚ\u0005\u0004\u0003\u0002Ö×\u0007\u0007\u0002\u0002×Ù\u0005\u0004\u0003\u0002ØÖ\u0003\u0002\u0002\u0002ÙÜ\u0003\u0002\u0002\u0002ÚØ\u0003\u0002\u0002\u0002ÚÛ\u0003\u0002\u0002\u0002Û\u0011\u0003\u0002\u0002\u0002ÜÚ\u0003\u0002\u0002\u0002Ýß\u0005\u0018\r\u0002Þà\u0005\u0014\u000b\u0002ßÞ\u0003\u0002\u0002\u0002ßà\u0003\u0002\u0002\u0002à\u0013\u0003\u0002\u0002\u0002áâ\u0005\u0004\u0003\u0002â\u0015\u0003\u0002\u0002\u0002ãä\u0005\u0004\u0003\u0002ä\u0017\u0003\u0002\u0002\u0002åæ\u0005\u0016\f\u0002æè\u0007\u0003\u0002\u0002çé\u0005\n\u0006\u0002èç\u0003\u0002\u0002\u0002èé\u0003\u0002\u0002\u0002éê\u0003\u0002\u0002\u0002êë\u0007\u0004\u0002\u0002ë\u0019\u0003\u0002\u0002\u0002ìí\u0007\u0011\u0002\u0002íï\u0005\u001c\u000f\u0002îð\u0005\u001e\u0010\u0002ïî\u0003\u0002\u0002\u0002ðñ\u0003\u0002\u0002\u0002ñï\u0003\u0002\u0002\u0002ñò\u0003\u0002\u0002\u0002òô\u0003\u0002\u0002\u0002óõ\u0005$\u0013\u0002ôó\u0003\u0002\u0002\u0002ôõ\u0003\u0002\u0002\u0002õö\u0003\u0002\u0002\u0002ö÷\u0007\u0016\u0002\u0002÷\u001b\u0003\u0002\u0002\u0002øù\u0005\u0004\u0003\u0002ù\u001d\u0003\u0002\u0002\u0002úû\u0007\u0013\u0002\u0002ûü\u0005\"\u0012\u0002üý\u0007\u0014\u0002\u0002ýþ\u0005 \u0011\u0002þ\u001f\u0003\u0002\u0002\u0002ÿĄ\u0005\u000e\b\u0002Āā\u0007\u0006\u0002\u0002āă\u0005\u000e\b\u0002ĂĀ\u0003\u0002\u0002\u0002ăĆ\u0003\u0002\u0002\u0002ĄĂ\u0003\u0002\u0002\u0002Ąą\u0003\u0002\u0002\u0002ą!\u0003\u0002\u0002\u0002ĆĄ\u0003\u0002\u0002\u0002ćĈ\u0005\u0004\u0003\u0002Ĉ#\u0003\u0002\u0002\u0002ĉĊ\u0007\u0015\u0002\u0002Ċċ\u0005 \u0011\u0002ċ%\u0003\u0002\u0002\u0002Čđ\u0005(\u0015\u0002čĎ\u0007\u0006\u0002\u0002ĎĐ\u0005(\u0015\u0002ďč\u0003\u0002\u0002\u0002Đē\u0003\u0002\u0002\u0002đď\u0003\u0002\u0002\u0002đĒ\u0003\u0002\u0002\u0002Ē'\u0003\u0002\u0002\u0002ēđ\u0003\u0002\u0002\u0002Ĕę\u0005\u0004\u0003\u0002ĕĖ\u0007\u0007\u0002\u0002ĖĘ\u0005\u0004\u0003\u0002ėĕ\u0003\u0002\u0002\u0002Ęě\u0003\u0002\u0002\u0002ęė\u0003\u0002\u0002\u0002ęĚ\u0003\u0002\u0002\u0002Ě)\u0003\u0002\u0002\u0002ěę\u0003\u0002\u0002\u0002Ĝĝ\u0005\u0004\u0003\u0002ĝ+\u0003\u0002\u0002\u0002ĞĤ\u0005.\u0018\u0002ğĠ\u00052\u001a\u0002Ġġ\u0005.\u0018\u0002ġģ\u0003\u0002\u0002\u0002Ģğ\u0003\u0002\u0002\u0002ģĦ\u0003\u0002\u0002\u0002ĤĢ\u0003\u0002\u0002\u0002Ĥĥ\u0003\u0002\u0002\u0002ĥ-\u0003\u0002\u0002\u0002ĦĤ\u0003\u0002\u0002\u0002ħĨ\u0007\u0003\u0002\u0002Ĩĩ\u0005,\u0017\u0002ĩĪ\u0007\u0004\u0002\u0002Īĭ\u0003\u0002\u0002\u0002īĭ\u00050\u0019\u0002Ĭħ\u0003\u0002\u0002\u0002Ĭī\u0003\u0002\u0002\u0002ĭ/\u0003\u0002\u0002\u0002Įį\u0005\n\u0006\u0002įİ\u00054\u001b\u0002İı\u00056\u001c\u0002ı1\u0003\u0002\u0002\u0002Ĳĳ\t\u0003\u0002\u0002ĳ3\u0003\u0002\u0002\u0002Ĵł\u0007\b\u0002\u0002ĵł\u0007\t\u0002\u0002Ķł\u0007\n\u0002\u0002ķł\u0007\u000b\u0002\u0002ĸł\u0007\f\u0002\u0002Ĺł\u0007\r\u0002\u0002ĺł\u0007\u000e\u0002\u0002Ļł\u0007\u001a\u0002\u0002ļł\u0007\u001b\u0002\u0002Ľľ\u0007\u001c\u0002\u0002ľł\u0007\u001b\u0002\u0002Ŀł\u0007\u001d\u0002\u0002ŀł\u0007\u001e\u0002\u0002ŁĴ\u0003\u0002\u0002\u0002Łĵ\u0003\u0002\u0002\u0002ŁĶ\u0003\u0002\u0002\u0002Łķ\u0003\u0002\u0002\u0002Łĸ\u0003\u0002\u0002\u0002ŁĹ\u0003\u0002\u0002\u0002Łĺ\u0003\u0002\u0002\u0002ŁĻ\u0003\u0002\u0002\u0002Łļ\u0003\u0002\u0002\u0002ŁĽ\u0003\u0002\u0002\u0002ŁĿ\u0003\u0002\u0002\u0002Łŀ\u0003\u0002\u0002\u0002ł5\u0003\u0002\u0002\u0002Ńŏ\u0007>\u0002\u0002ńŏ\u0007?\u0002\u0002Ņŏ\u0007@\u0002\u0002ņŏ\u0007i\u0002\u0002Ňŏ\u0007\u001f\u0002\u0002ňŏ\u00058\u001d\u0002ŉŏ\u0005\f\u0007\u0002Ŋŏ\u0007<\u0002\u0002ŋŏ\u0007=\u0002\u0002Ōŏ\u0005\u0004\u0003\u0002ōŏ\u0007j\u0002\u0002ŎŃ\u0003\u0002\u0002\u0002Ŏń\u0003\u0002\u0002\u0002ŎŅ\u0003\u0002\u0002\u0002Ŏņ\u0003\u0002\u0002\u0002ŎŇ\u0003\u0002\u0002\u0002Ŏň\u0003\u0002\u0002\u0002Ŏŉ\u0003\u0002\u0002\u0002ŎŊ\u0003\u0002\u0002\u0002Ŏŋ\u0003\u0002\u0002\u0002ŎŌ\u0003\u0002\u0002\u0002Ŏō\u0003\u0002\u0002\u0002ŏ7\u0003\u0002\u0002\u0002Őő\u0007\u0003\u0002\u0002őŖ\u00056\u001c\u0002Œœ\u0007\u0006\u0002\u0002œŕ\u00056\u001c\u0002ŔŒ\u0003\u0002\u0002\u0002ŕŘ\u0003\u0002\u0002\u0002ŖŔ\u0003\u0002\u0002\u0002Ŗŗ\u0003\u0002\u0002\u0002ŗř\u0003\u0002\u0002\u0002ŘŖ\u0003\u0002\u0002\u0002řŚ\u0007\u0004\u0002\u0002Ś9\u0003\u0002\u0002\u0002śŠ\u0005<\u001f\u0002Ŝŝ\u0007 \u0002\u0002ŝş\u0005<\u001f\u0002ŞŜ\u0003\u0002\u0002\u0002şŢ\u0003\u0002\u0002\u0002ŠŞ\u0003\u0002\u0002\u0002Šš\u0003\u0002\u0002\u0002š;\u0003\u0002\u0002\u0002ŢŠ\u0003\u0002\u0002\u0002ţŤ\u0005> \u0002Ťť\u0005@!\u0002ťŦ\u0005B\"\u0002Ŧ=\u0003\u0002\u0002\u0002ŧŨ\u0005\u0004\u0003\u0002Ũ?\u0003\u0002\u0002\u0002ũŪ\t\u0004\u0002\u0002ŪA\u0003\u0002\u0002\u0002ūŮ\u0005\u0004\u0003\u0002ŬŮ\u0005D#\u0002ŭū\u0003\u0002\u0002\u0002ŭŬ\u0003\u0002\u0002\u0002ŮC\u0003\u0002\u0002\u0002ůŰ\u0007\u0003\u0002\u0002Űű\u0005\u0004\u0003\u0002űŲ\u0007\u0006\u0002\u0002Ųų\u0005\u0004\u0003\u0002ųŴ\u0003\u0002\u0002\u0002Ŵŵ\u0007\u0004\u0002\u0002ŵE\u0003\u0002\u0002\u0002ŶŻ\u0005\n\u0006\u0002ŷŸ\u0007\u0006\u0002\u0002Ÿź\u0005\n\u0006\u0002Źŷ\u0003\u0002\u0002\u0002źŽ\u0003\u0002\u0002\u0002ŻŹ\u0003\u0002\u0002\u0002Żż\u0003\u0002\u0002\u0002żG\u0003\u0002\u0002\u0002ŽŻ\u0003\u0002\u0002\u0002žƃ\u0005\n\u0006\u0002ſƀ\u0007\u0006\u0002\u0002ƀƂ\u0005\n\u0006\u0002Ɓſ\u0003\u0002\u0002\u0002Ƃƅ\u0003\u0002\u0002\u0002ƃƁ\u0003\u0002\u0002\u0002ƃƄ\u0003\u0002\u0002\u0002ƄI\u0003\u0002\u0002\u0002ƅƃ\u0003\u0002\u0002\u0002ƆƇ\u0005,\u0017\u0002ƇK\u0003\u0002\u0002\u0002ƈƍ\u0005N(\u0002ƉƊ\u0007\u0006\u0002\u0002Ɗƌ\u0005N(\u0002ƋƉ\u0003\u0002\u0002\u0002ƌƏ\u0003\u0002\u0002\u0002ƍƋ\u0003\u0002\u0002\u0002ƍƎ\u0003\u0002\u0002\u0002ƎM\u0003\u0002\u0002\u0002Əƍ\u0003\u0002\u0002\u0002Ɛƒ\u0005\n\u0006\u0002ƑƓ\t\u0005\u0002\u0002ƒƑ\u0003\u0002\u0002\u0002ƒƓ\u0003\u0002\u0002\u0002ƓƖ\u0003\u0002\u0002\u0002Ɣƕ\u00071\u0002\u0002ƕƗ\t\u0006\u0002\u0002ƖƔ\u0003\u0002\u0002\u0002ƖƗ\u0003\u0002\u0002\u0002ƗO\u0003\u0002\u0002\u0002Ƙƙ\u0007?\u0002\u0002ƙQ\u0003\u0002\u0002\u0002ƚƛ\u0007?\u0002\u0002ƛS\u0003\u0002\u0002\u0002Ɯơ\u0005V,\u0002Ɲƞ\u0007\u0006\u0002\u0002ƞƠ\u0005V,\u0002ƟƝ\u0003\u0002\u0002\u0002Ơƣ\u0003\u0002\u0002\u0002ơƟ\u0003\u0002\u0002\u0002ơƢ\u0003\u0002\u0002\u0002ƢU\u0003\u0002\u0002\u0002ƣơ\u0003\u0002\u0002\u0002Ƥƥ\t\u0007\u0002\u0002ƥW\u0003\u0002\u0002\u0002Ʀƫ\u0005Z.\u0002Ƨƨ\u0007\u0006\u0002\u0002ƨƪ\u0005Z.\u0002ƩƧ\u0003\u0002\u0002\u0002ƪƭ\u0003\u0002\u0002\u0002ƫƩ\u0003\u0002\u0002\u0002ƫƬ\u0003\u0002\u0002\u0002ƬY\u0003\u0002\u0002\u0002ƭƫ\u0003\u0002\u0002\u0002ƮƯ\t\b\u0002\u0002Ư[\u0003\u0002\u0002\u0002.`fmqxz\u0089\u008d\u008f\u0094\u0098\u009c ¤®±·ÀÅÉÍÓÚßèñôĄđęĤĬŁŎŖŠŭŻƃƍƒƖơƫ".toCharArray());
      _decisionToDFA = new DFA[_ATN.getNumberOfDecisions()];

      for(i = 0; i < _ATN.getNumberOfDecisions(); ++i) {
         _decisionToDFA[i] = new DFA(_ATN.getDecisionState(i), i);
      }

   }

   public static class KeywordContext extends ParserRuleContext {
      public TerminalNode GROUP() {
         return this.getToken(39, 0);
      }

      public TerminalNode ORDER() {
         return this.getToken(44, 0);
      }

      public KeywordContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 0;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterKeyword(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitKeyword(this);
         }

      }
   }

   public static class Id_or_keywordContext extends ParserRuleContext {
      public TerminalNode IDENTIFIER() {
         return this.getToken(105, 0);
      }

      public KeywordContext keyword() {
         return (KeywordContext)this.getRuleContext(KeywordContext.class, 0);
      }

      public Id_or_keywordContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 1;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterId_or_keyword(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitId_or_keyword(this);
         }

      }
   }

   public static class StatementContext extends ParserRuleContext {
      public TerminalNode SELECT() {
         return this.getToken(14, 0);
      }

      public TerminalNode FROM() {
         return this.getToken(16, 0);
      }

      public ObjectListContext objectList() {
         return (ObjectListContext)this.getRuleContext(ObjectListContext.class, 0);
      }

      public TerminalNode EOF() {
         return this.getToken(-1, 0);
      }

      public List fieldList() {
         return this.getRuleContexts(FieldListContext.class);
      }

      public FieldListContext fieldList(int i) {
         return (FieldListContext)this.getRuleContext(FieldListContext.class, i);
      }

      public TerminalNode USING() {
         return this.getToken(21, 0);
      }

      public TerminalNode SCOPE() {
         return this.getToken(22, 0);
      }

      public FilterScopeContext filterScope() {
         return (FilterScopeContext)this.getRuleContext(FilterScopeContext.class, 0);
      }

      public TerminalNode WHERE() {
         return this.getToken(23, 0);
      }

      public ConditionExpressionsContext conditionExpressions() {
         return (ConditionExpressionsContext)this.getRuleContext(ConditionExpressionsContext.class, 0);
      }

      public TerminalNode WITH() {
         return this.getToken(36, 0);
      }

      public TerminalNode GROUP() {
         return this.getToken(39, 0);
      }

      public List BY() {
         return this.getTokens(40);
      }

      public TerminalNode BY(int i) {
         return this.getToken(40, i);
      }

      public TerminalNode ORDER() {
         return this.getToken(44, 0);
      }

      public FieldOrderByListContext fieldOrderByList() {
         return (FieldOrderByListContext)this.getRuleContext(FieldOrderByListContext.class, 0);
      }

      public TerminalNode LIMIT() {
         return this.getToken(50, 0);
      }

      public NumberOfRowsToReturnContext numberOfRowsToReturn() {
         return (NumberOfRowsToReturnContext)this.getRuleContext(NumberOfRowsToReturnContext.class, 0);
      }

      public TerminalNode OFFSET() {
         return this.getToken(51, 0);
      }

      public NumberOfRowsToSkipContext numberOfRowsToSkip() {
         return (NumberOfRowsToSkipContext)this.getRuleContext(NumberOfRowsToSkipContext.class, 0);
      }

      public TerminalNode FOR() {
         return this.getToken(52, 0);
      }

      public ForClauseContext forClause() {
         return (ForClauseContext)this.getRuleContext(ForClauseContext.class, 0);
      }

      public TerminalNode UPDATE() {
         return this.getToken(55, 0);
      }

      public UpdateClauseContext updateClause() {
         return (UpdateClauseContext)this.getRuleContext(UpdateClauseContext.class, 0);
      }

      public FieldExpressionContext fieldExpression() {
         return (FieldExpressionContext)this.getRuleContext(FieldExpressionContext.class, 0);
      }

      public FieldGroupByListContext fieldGroupByList() {
         return (FieldGroupByListContext)this.getRuleContext(FieldGroupByListContext.class, 0);
      }

      public TerminalNode ROLLUP() {
         return this.getToken(41, 0);
      }

      public FieldSubtotalGroupByListContext fieldSubtotalGroupByList() {
         return (FieldSubtotalGroupByListContext)this.getRuleContext(FieldSubtotalGroupByListContext.class, 0);
      }

      public TerminalNode CUBE() {
         return this.getToken(42, 0);
      }

      public TerminalNode HAVING() {
         return this.getToken(43, 0);
      }

      public HavingConditionExpressionContext havingConditionExpression() {
         return (HavingConditionExpressionContext)this.getRuleContext(HavingConditionExpressionContext.class, 0);
      }

      public TerminalNode DATA() {
         return this.getToken(37, 0);
      }

      public TerminalNode CATEGORY() {
         return this.getToken(38, 0);
      }

      public FilteringExpressionContext filteringExpression() {
         return (FilteringExpressionContext)this.getRuleContext(FilteringExpressionContext.class, 0);
      }

      public StatementContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 2;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterStatement(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitStatement(this);
         }

      }
   }

   public static class FieldListContext extends ParserRuleContext {
      public List fieldElement() {
         return this.getRuleContexts(FieldElementContext.class);
      }

      public FieldElementContext fieldElement(int i) {
         return (FieldElementContext)this.getRuleContext(FieldElementContext.class, i);
      }

      public FieldListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 3;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldList(this);
         }

      }
   }

   public static class ObjectListContext extends ParserRuleContext {
      public List objectType() {
         return this.getRuleContexts(ObjectTypeContext.class);
      }

      public ObjectTypeContext objectType(int i) {
         return (ObjectTypeContext)this.getRuleContext(ObjectTypeContext.class, i);
      }

      public ObjectListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 18;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterObjectList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitObjectList(this);
         }

      }
   }

   public static class FilterScopeContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public FilterScopeContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 20;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFilterScope(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFilterScope(this);
         }

      }
   }

   public static class ConditionExpressionsContext extends ParserRuleContext {
      public List conditionExpression() {
         return this.getRuleContexts(ConditionExpressionContext.class);
      }

      public ConditionExpressionContext conditionExpression(int i) {
         return (ConditionExpressionContext)this.getRuleContext(ConditionExpressionContext.class, i);
      }

      public List logicalOperator() {
         return this.getRuleContexts(LogicalOperatorContext.class);
      }

      public LogicalOperatorContext logicalOperator(int i) {
         return (LogicalOperatorContext)this.getRuleContext(LogicalOperatorContext.class, i);
      }

      public ConditionExpressionsContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 21;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterConditionExpressions(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitConditionExpressions(this);
         }

      }
   }

   public static class FilteringExpressionContext extends ParserRuleContext {
      public List dataCategorySelection() {
         return this.getRuleContexts(DataCategorySelectionContext.class);
      }

      public DataCategorySelectionContext dataCategorySelection(int i) {
         return (DataCategorySelectionContext)this.getRuleContext(DataCategorySelectionContext.class, i);
      }

      public List AND() {
         return this.getTokens(30);
      }

      public TerminalNode AND(int i) {
         return this.getToken(30, i);
      }

      public FilteringExpressionContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 28;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFilteringExpression(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFilteringExpression(this);
         }

      }
   }

   public static class FieldExpressionContext extends ParserRuleContext {
      public FieldElementContext fieldElement() {
         return (FieldElementContext)this.getRuleContext(FieldElementContext.class, 0);
      }

      public ComparisonOperatorContext comparisonOperator() {
         return (ComparisonOperatorContext)this.getRuleContext(ComparisonOperatorContext.class, 0);
      }

      public ValueContext value() {
         return (ValueContext)this.getRuleContext(ValueContext.class, 0);
      }

      public FieldExpressionContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 23;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldExpression(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldExpression(this);
         }

      }
   }

   public static class FieldGroupByListContext extends ParserRuleContext {
      public List fieldElement() {
         return this.getRuleContexts(FieldElementContext.class);
      }

      public FieldElementContext fieldElement(int i) {
         return (FieldElementContext)this.getRuleContext(FieldElementContext.class, i);
      }

      public FieldGroupByListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 34;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldGroupByList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldGroupByList(this);
         }

      }
   }

   public static class FieldSubtotalGroupByListContext extends ParserRuleContext {
      public List fieldElement() {
         return this.getRuleContexts(FieldElementContext.class);
      }

      public FieldElementContext fieldElement(int i) {
         return (FieldElementContext)this.getRuleContext(FieldElementContext.class, i);
      }

      public FieldSubtotalGroupByListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 35;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldSubtotalGroupByList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldSubtotalGroupByList(this);
         }

      }
   }

   public static class HavingConditionExpressionContext extends ParserRuleContext {
      public ConditionExpressionsContext conditionExpressions() {
         return (ConditionExpressionsContext)this.getRuleContext(ConditionExpressionsContext.class, 0);
      }

      public HavingConditionExpressionContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 36;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterHavingConditionExpression(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitHavingConditionExpression(this);
         }

      }
   }

   public static class FieldOrderByListContext extends ParserRuleContext {
      public List fieldOrderByElement() {
         return this.getRuleContexts(FieldOrderByElementContext.class);
      }

      public FieldOrderByElementContext fieldOrderByElement(int i) {
         return (FieldOrderByElementContext)this.getRuleContext(FieldOrderByElementContext.class, i);
      }

      public FieldOrderByListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 37;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldOrderByList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldOrderByList(this);
         }

      }
   }

   public static class NumberOfRowsToReturnContext extends ParserRuleContext {
      public TerminalNode INTEGER() {
         return this.getToken(61, 0);
      }

      public NumberOfRowsToReturnContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 39;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterNumberOfRowsToReturn(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitNumberOfRowsToReturn(this);
         }

      }
   }

   public static class NumberOfRowsToSkipContext extends ParserRuleContext {
      public TerminalNode INTEGER() {
         return this.getToken(61, 0);
      }

      public NumberOfRowsToSkipContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 40;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterNumberOfRowsToSkip(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitNumberOfRowsToSkip(this);
         }

      }
   }

   public static class ForClauseContext extends ParserRuleContext {
      public List forElement() {
         return this.getRuleContexts(ForElementContext.class);
      }

      public ForElementContext forElement(int i) {
         return (ForElementContext)this.getRuleContext(ForElementContext.class, i);
      }

      public ForClauseContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 41;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterForClause(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitForClause(this);
         }

      }
   }

   public static class UpdateClauseContext extends ParserRuleContext {
      public List updateElement() {
         return this.getRuleContexts(UpdateElementContext.class);
      }

      public UpdateElementContext updateElement(int i) {
         return (UpdateElementContext)this.getRuleContext(UpdateElementContext.class, i);
      }

      public UpdateClauseContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 43;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterUpdateClause(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitUpdateClause(this);
         }

      }
   }

   public static class FieldElementContext extends ParserRuleContext {
      public SubqueryContext subquery() {
         return (SubqueryContext)this.getRuleContext(SubqueryContext.class, 0);
      }

      public FieldNameContext fieldName() {
         return (FieldNameContext)this.getRuleContext(FieldNameContext.class, 0);
      }

      public FunctionCallContext functionCall() {
         return (FunctionCallContext)this.getRuleContext(FunctionCallContext.class, 0);
      }

      public TypeOfClauseContext typeOfClause() {
         return (TypeOfClauseContext)this.getRuleContext(TypeOfClauseContext.class, 0);
      }

      public FieldElementContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 4;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldElement(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldElement(this);
         }

      }
   }

   public static class SubqueryContext extends ParserRuleContext {
      public TerminalNode SELECT() {
         return this.getToken(14, 0);
      }

      public FieldListContext fieldList() {
         return (FieldListContext)this.getRuleContext(FieldListContext.class, 0);
      }

      public TerminalNode FROM() {
         return this.getToken(16, 0);
      }

      public ObjectListContext objectList() {
         return (ObjectListContext)this.getRuleContext(ObjectListContext.class, 0);
      }

      public TerminalNode WHERE() {
         return this.getToken(23, 0);
      }

      public ConditionExpressionsContext conditionExpressions() {
         return (ConditionExpressionsContext)this.getRuleContext(ConditionExpressionsContext.class, 0);
      }

      public TerminalNode ORDER() {
         return this.getToken(44, 0);
      }

      public TerminalNode BY() {
         return this.getToken(40, 0);
      }

      public FieldOrderByListContext fieldOrderByList() {
         return (FieldOrderByListContext)this.getRuleContext(FieldOrderByListContext.class, 0);
      }

      public TerminalNode LIMIT() {
         return this.getToken(50, 0);
      }

      public NumberOfRowsToReturnContext numberOfRowsToReturn() {
         return (NumberOfRowsToReturnContext)this.getRuleContext(NumberOfRowsToReturnContext.class, 0);
      }

      public TerminalNode OFFSET() {
         return this.getToken(51, 0);
      }

      public NumberOfRowsToSkipContext numberOfRowsToSkip() {
         return (NumberOfRowsToSkipContext)this.getRuleContext(NumberOfRowsToSkipContext.class, 0);
      }

      public SubqueryContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 5;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterSubquery(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitSubquery(this);
         }

      }
   }

   public static class FieldNameContext extends ParserRuleContext {
      public FieldContext field() {
         return (FieldContext)this.getRuleContext(FieldContext.class, 0);
      }

      public AliasContext alias() {
         return (AliasContext)this.getRuleContext(AliasContext.class, 0);
      }

      public FieldNameContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 6;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldName(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldName(this);
         }

      }
   }

   public static class FunctionCallContext extends ParserRuleContext {
      public FunctionContext function() {
         return (FunctionContext)this.getRuleContext(FunctionContext.class, 0);
      }

      public AliasContext alias() {
         return (AliasContext)this.getRuleContext(AliasContext.class, 0);
      }

      public FunctionCallContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 8;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFunctionCall(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFunctionCall(this);
         }

      }
   }

   public static class TypeOfClauseContext extends ParserRuleContext {
      public TerminalNode TYPEOF() {
         return this.getToken(15, 0);
      }

      public TypeOfFieldContext typeOfField() {
         return (TypeOfFieldContext)this.getRuleContext(TypeOfFieldContext.class, 0);
      }

      public TerminalNode END() {
         return this.getToken(20, 0);
      }

      public List whenThenClause() {
         return this.getRuleContexts(WhenThenClauseContext.class);
      }

      public WhenThenClauseContext whenThenClause(int i) {
         return (WhenThenClauseContext)this.getRuleContext(WhenThenClauseContext.class, i);
      }

      public ElseClauseContext elseClause() {
         return (ElseClauseContext)this.getRuleContext(ElseClauseContext.class, 0);
      }

      public TypeOfClauseContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 12;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterTypeOfClause(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitTypeOfClause(this);
         }

      }
   }

   public static class FieldContext extends ParserRuleContext {
      public List id_or_keyword() {
         return this.getRuleContexts(Id_or_keywordContext.class);
      }

      public Id_or_keywordContext id_or_keyword(int i) {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, i);
      }

      public FieldContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 7;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterField(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitField(this);
         }

      }
   }

   public static class AliasContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public AliasContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 9;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterAlias(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitAlias(this);
         }

      }
   }

   public static class FunctionContext extends ParserRuleContext {
      public FunctionNameContext functionName() {
         return (FunctionNameContext)this.getRuleContext(FunctionNameContext.class, 0);
      }

      public FieldElementContext fieldElement() {
         return (FieldElementContext)this.getRuleContext(FieldElementContext.class, 0);
      }

      public FunctionContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 11;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFunction(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFunction(this);
         }

      }
   }

   public static class FunctionNameContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public FunctionNameContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 10;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFunctionName(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFunctionName(this);
         }

      }
   }

   public static class TypeOfFieldContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public TypeOfFieldContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 13;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterTypeOfField(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitTypeOfField(this);
         }

      }
   }

   public static class WhenThenClauseContext extends ParserRuleContext {
      public TerminalNode WHEN() {
         return this.getToken(17, 0);
      }

      public WhenObjectTypeContext whenObjectType() {
         return (WhenObjectTypeContext)this.getRuleContext(WhenObjectTypeContext.class, 0);
      }

      public TerminalNode THEN() {
         return this.getToken(18, 0);
      }

      public WhenFieldListContext whenFieldList() {
         return (WhenFieldListContext)this.getRuleContext(WhenFieldListContext.class, 0);
      }

      public WhenThenClauseContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 14;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterWhenThenClause(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitWhenThenClause(this);
         }

      }
   }

   public static class ElseClauseContext extends ParserRuleContext {
      public TerminalNode ELSE() {
         return this.getToken(19, 0);
      }

      public WhenFieldListContext whenFieldList() {
         return (WhenFieldListContext)this.getRuleContext(WhenFieldListContext.class, 0);
      }

      public ElseClauseContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 17;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterElseClause(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitElseClause(this);
         }

      }
   }

   public static class WhenObjectTypeContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public WhenObjectTypeContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 16;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterWhenObjectType(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitWhenObjectType(this);
         }

      }
   }

   public static class WhenFieldListContext extends ParserRuleContext {
      public List fieldName() {
         return this.getRuleContexts(FieldNameContext.class);
      }

      public FieldNameContext fieldName(int i) {
         return (FieldNameContext)this.getRuleContext(FieldNameContext.class, i);
      }

      public WhenFieldListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 15;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterWhenFieldList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitWhenFieldList(this);
         }

      }
   }

   public static class ObjectTypeContext extends ParserRuleContext {
      public List id_or_keyword() {
         return this.getRuleContexts(Id_or_keywordContext.class);
      }

      public Id_or_keywordContext id_or_keyword(int i) {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, i);
      }

      public ObjectTypeContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 19;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterObjectType(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitObjectType(this);
         }

      }
   }

   public static class ConditionExpressionContext extends ParserRuleContext {
      public ConditionExpressionsContext conditionExpressions() {
         return (ConditionExpressionsContext)this.getRuleContext(ConditionExpressionsContext.class, 0);
      }

      public FieldExpressionContext fieldExpression() {
         return (FieldExpressionContext)this.getRuleContext(FieldExpressionContext.class, 0);
      }

      public ConditionExpressionContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 22;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterConditionExpression(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitConditionExpression(this);
         }

      }
   }

   public static class LogicalOperatorContext extends ParserRuleContext {
      public TerminalNode AND() {
         return this.getToken(30, 0);
      }

      public TerminalNode OR() {
         return this.getToken(31, 0);
      }

      public TerminalNode NOT() {
         return this.getToken(26, 0);
      }

      public LogicalOperatorContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 24;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterLogicalOperator(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitLogicalOperator(this);
         }

      }
   }

   public static class ComparisonOperatorContext extends ParserRuleContext {
      public TerminalNode LIKE() {
         return this.getToken(24, 0);
      }

      public TerminalNode IN() {
         return this.getToken(25, 0);
      }

      public TerminalNode NOT() {
         return this.getToken(26, 0);
      }

      public TerminalNode INCLUDES() {
         return this.getToken(27, 0);
      }

      public TerminalNode EXCLUDES() {
         return this.getToken(28, 0);
      }

      public ComparisonOperatorContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 25;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterComparisonOperator(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitComparisonOperator(this);
         }

      }
   }

   public static class ValueContext extends ParserRuleContext {
      public TerminalNode REAL() {
         return this.getToken(60, 0);
      }

      public TerminalNode INTEGER() {
         return this.getToken(61, 0);
      }

      public TerminalNode DATE_LITERAL() {
         return this.getToken(62, 0);
      }

      public TerminalNode STRING() {
         return this.getToken(103, 0);
      }

      public TerminalNode NULL() {
         return this.getToken(29, 0);
      }

      public SetContext set() {
         return (SetContext)this.getRuleContext(SetContext.class, 0);
      }

      public SubqueryContext subquery() {
         return (SubqueryContext)this.getRuleContext(SubqueryContext.class, 0);
      }

      public TerminalNode TRUE() {
         return this.getToken(58, 0);
      }

      public TerminalNode FALSE() {
         return this.getToken(59, 0);
      }

      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public TerminalNode EL() {
         return this.getToken(104, 0);
      }

      public ValueContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 26;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterValue(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitValue(this);
         }

      }
   }

   public static class SetContext extends ParserRuleContext {
      public List value() {
         return this.getRuleContexts(ValueContext.class);
      }

      public ValueContext value(int i) {
         return (ValueContext)this.getRuleContext(ValueContext.class, i);
      }

      public SetContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 27;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterSet(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitSet(this);
         }

      }
   }

   public static class DataCategorySelectionContext extends ParserRuleContext {
      public DataCategoryGroupNameContext dataCategoryGroupName() {
         return (DataCategoryGroupNameContext)this.getRuleContext(DataCategoryGroupNameContext.class, 0);
      }

      public FilteringSelectorContext filteringSelector() {
         return (FilteringSelectorContext)this.getRuleContext(FilteringSelectorContext.class, 0);
      }

      public DataCategoryNameContext dataCategoryName() {
         return (DataCategoryNameContext)this.getRuleContext(DataCategoryNameContext.class, 0);
      }

      public DataCategorySelectionContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 29;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterDataCategorySelection(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitDataCategorySelection(this);
         }

      }
   }

   public static class DataCategoryGroupNameContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public DataCategoryGroupNameContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 30;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterDataCategoryGroupName(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitDataCategoryGroupName(this);
         }

      }
   }

   public static class FilteringSelectorContext extends ParserRuleContext {
      public TerminalNode AT() {
         return this.getToken(32, 0);
      }

      public TerminalNode ABOVE() {
         return this.getToken(33, 0);
      }

      public TerminalNode BELOW() {
         return this.getToken(34, 0);
      }

      public TerminalNode ABOVE_OR_BELOW() {
         return this.getToken(35, 0);
      }

      public FilteringSelectorContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 31;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFilteringSelector(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFilteringSelector(this);
         }

      }
   }

   public static class DataCategoryNameContext extends ParserRuleContext {
      public Id_or_keywordContext id_or_keyword() {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, 0);
      }

      public DataCategoryListContext dataCategoryList() {
         return (DataCategoryListContext)this.getRuleContext(DataCategoryListContext.class, 0);
      }

      public DataCategoryNameContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 32;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterDataCategoryName(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitDataCategoryName(this);
         }

      }
   }

   public static class DataCategoryListContext extends ParserRuleContext {
      public List id_or_keyword() {
         return this.getRuleContexts(Id_or_keywordContext.class);
      }

      public Id_or_keywordContext id_or_keyword(int i) {
         return (Id_or_keywordContext)this.getRuleContext(Id_or_keywordContext.class, i);
      }

      public DataCategoryListContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 33;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterDataCategoryList(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitDataCategoryList(this);
         }

      }
   }

   public static class FieldOrderByElementContext extends ParserRuleContext {
      public FieldElementContext fieldElement() {
         return (FieldElementContext)this.getRuleContext(FieldElementContext.class, 0);
      }

      public TerminalNode NULLS() {
         return this.getToken(47, 0);
      }

      public TerminalNode ASC() {
         return this.getToken(45, 0);
      }

      public TerminalNode DESC() {
         return this.getToken(46, 0);
      }

      public TerminalNode FIRST() {
         return this.getToken(48, 0);
      }

      public TerminalNode LAST() {
         return this.getToken(49, 0);
      }

      public FieldOrderByElementContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 38;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterFieldOrderByElement(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitFieldOrderByElement(this);
         }

      }
   }

   public static class ForElementContext extends ParserRuleContext {
      public TerminalNode VIEW() {
         return this.getToken(53, 0);
      }

      public TerminalNode REFERENCE() {
         return this.getToken(54, 0);
      }

      public TerminalNode UPDATE() {
         return this.getToken(55, 0);
      }

      public ForElementContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 42;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterForElement(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitForElement(this);
         }

      }
   }

   public static class UpdateElementContext extends ParserRuleContext {
      public TerminalNode TRACKING() {
         return this.getToken(56, 0);
      }

      public TerminalNode VIEWSTAT() {
         return this.getToken(57, 0);
      }

      public UpdateElementContext(ParserRuleContext parent, int invokingState) {
         super(parent, invokingState);
      }

      public int getRuleIndex() {
         return 44;
      }

      public void enterRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).enterUpdateElement(this);
         }

      }

      public void exitRule(ParseTreeListener listener) {
         if (listener instanceof SOQLListener) {
            ((SOQLListener)listener).exitUpdateElement(this);
         }

      }
   }
}
