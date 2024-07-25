package com.streamsets.pipeline.lib.jdbc.parser.sql;

import org.parboiled.BaseParser;
import org.parboiled.Rule;
import org.parboiled.annotations.BuildParseTree;

@BuildParseTree
public class SQLParser extends BaseParser {
   static final String SCHEMA_NAME_RULE = "Schema";
   static final String TABLE_NAME_RULE = "Table";
   static final String COLUMN_NAME_RULE = "ColumnName";
   static final String COLUMN_VALUE_RULE = "ColumnValue";
   static final String WHERE_CLAUSE_RULE = "WhereClause";
   static final String BLOB_CONTENT_RULE = "BlobContent";
   static final String CLOB_CONTENT_RULE = "ClobContent";
   static final String DECLARATION_RULE = "Declaration";
   static final String ESCAPE_RULE = "Escaped";
   static final String LOB_BUFFER_RULE = "LobBuffer";
   static final String LOB_COLUMN_RULE = "LobColumn";
   static final String LOB_LEN_RULE = "LobLen";
   static final String LOB_OFFSET_RULE = "LobOffset";
   static final String LOB_TARGET_RULE = "LobTarget";
   static final String VAR_NAME_RULE = "VarName";
   static final String VAR_TYPE_RULE = "VarType";

   Rule Identifier() {
      return this.Sequence('"', this.Escaped("\""), new Object[]{'"'});
   }

   Rule ScalarValue() {
      return this.FirstOf(this.IgnoreCase("NULL"), this.Sequence('\'', this.Escaped("'"), new Object[]{'\''}), new Object[]{this.Escaped("'")});
   }

   Rule ColumnValue() {
      return this.ColumnValueOptions();
   }

   Rule ColumnValueOptions() {
      return this.FirstOf(this.EmptyFunc(), this.Func(), new Object[]{this.ScalarValue()});
   }

   Rule Escaped(String s) {
      return this.ZeroOrMore(this.FirstOf(this.Sequence(this.String("'"), s, new Object[0]), this.Sequence(this.TestNot(this.AnyOf(s)), ANY, new Object[0]), new Object[0])).suppressSubnodes();
   }

   Rule Func() {
      return this.Sequence(this.FuncName(), this.Ch('('), new Object[]{this.Sequence(this.ColumnValueOptions(), this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Ch(','), new Object[]{this.WhiteSpace(), this.ColumnValueOptions()})), new Object[0]), this.Ch(')')});
   }

   Rule EmptyFunc() {
      return this.Sequence(this.FuncName(), this.Ch('('), new Object[]{this.Ch(')')});
   }

   Rule TableAliasColname() {
      return this.FirstOf(this.Sequence(this.OneOrMore(this.FirstOf(this.CharRange('A', 'Z'), this.CharRange('a', 'z'), new Object[0])), this.Ch('.'), new Object[]{this.ColumnName()}), this.ColumnName(), new Object[0]);
   }

   Rule Name() {
      return this.OneOrMore(this.FirstOf(this.CharRange('0', '9'), this.CharRange('A', 'Z'), new Object[]{this.CharRange('a', 'z'), this.Ch('_')}));
   }

   Rule FuncName() {
      return this.Name();
   }

   Rule Schema() {
      return this.Identifier();
   }

   Rule Table() {
      return this.Identifier();
   }

   Rule ColumnName() {
      return this.FirstOf(this.IgnoreCase("ROWID"), this.Identifier(), new Object[0]);
   }

   Rule WhiteSpace() {
      return this.ZeroOrMore(this.AnyOf(new char[]{' ', '\n', '\t', '\r', '\f'}));
   }

   Rule Insert() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("INSERT"), new Object[]{this.WhiteSpace(), this.IgnoreCase("INTO"), this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.WhiteSpace(), this.Ch('('), this.WhiteSpace(), this.ColumnName(), this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Ch(','), new Object[]{this.WhiteSpace(), this.ColumnName()})), this.WhiteSpace(), this.Ch(')'), this.WhiteSpace(), this.IgnoreCase("VALUES"), this.WhiteSpace(), this.Ch('('), this.WhiteSpace(), this.ColumnValue(), this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Ch(','), new Object[]{this.WhiteSpace(), this.ColumnValue()})), this.Ch(')'), this.WhiteSpace()});
   }

   Rule ColumnNameValue() {
      return this.Sequence(this.WhiteSpace(), this.TableAliasColname(), new Object[]{this.WhiteSpace(), this.FirstOf(this.Ch('='), this.IgnoreCase("IS"), new Object[0]), this.WhiteSpace(), this.ColumnValue(), this.WhiteSpace()});
   }

   Rule MultipleColumnNameValues(String delim) {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase(delim), new Object[]{this.WhiteSpace(), this.ColumnNameValue()});
   }

   Rule WhereClause() {
      return this.Optional(this.Sequence(this.IgnoreCase("WHERE"), this.ColumnNameValue(), new Object[]{this.ZeroOrMore(this.MultipleColumnNameValues("AND"))}));
   }

   Rule TableAlias() {
      return this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Sequence(this.TestNot(this.IgnoreCase("SET")), this.TestNot(this.IgnoreCase("WHERE")), new Object[]{this.TestNot('(')}), new Object[]{this.OneOrMore(this.FirstOf(this.CharRange('A', 'Z'), this.CharRange('a', 'z'), new Object[0])), this.WhiteSpace()}));
   }

   Rule Update() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("UPDATE"), new Object[]{this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.TableAlias(), this.WhiteSpace(), this.IgnoreCase("SET"), this.ColumnNameValue(), this.ZeroOrMore(this.MultipleColumnNameValues(",")), this.WhiteSpace(), this.WhereClause()});
   }

   Rule Delete() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("DELETE"), new Object[]{this.WhiteSpace(), this.IgnoreCase("FROM"), this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.TableAlias(), this.WhiteSpace(), this.WhereClause()});
   }

   Rule Semicolon() {
      return this.Ch(';');
   }

   Rule Open() {
      return this.Ch('(');
   }

   Rule Close() {
      return this.Ch(')');
   }

   Rule NaturalNumber() {
      return this.OneOrMore(this.CharRange('0', '9'));
   }

   Rule Hex() {
      return this.OneOrMore(this.FirstOf(this.CharRange('0', '9'), this.CharRange('A', 'F'), new Object[]{this.CharRange('a', 'f')}));
   }

   Rule HexValue() {
      return this.Sequence(this.IgnoreCase("HEXTORAW"), this.Open(), new Object[]{this.Ch('\''), this.Hex(), this.Ch('\''), this.Close()});
   }

   Rule VarName() {
      return this.Name();
   }

   Rule UnsizedType() {
      return this.FirstOf(this.IgnoreCase("BLOB"), this.IgnoreCase("CLOB"), new Object[]{this.IgnoreCase("NBLOB"), this.IgnoreCase("NCLOB"), this.IgnoreCase("NUMBER")});
   }

   Rule SizedType() {
      return this.Sequence(this.FirstOf(this.IgnoreCase("VARCHAR2"), this.IgnoreCase("NVARCHAR2"), new Object[]{this.IgnoreCase("RAW")}), this.Open(), new Object[]{this.NaturalNumber(), this.Close()});
   }

   Rule VarType() {
      return this.FirstOf(this.SizedType(), this.UnsizedType(), new Object[0]);
   }

   Rule Declaration() {
      return this.Sequence(this.WhiteSpace(), this.VarName(), new Object[]{this.WhiteSpace(), this.VarType(), this.Semicolon()});
   }

   Rule Declare() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("DECLARE"), new Object[]{this.WhiteSpace(), this.OneOrMore(this.Declaration())});
   }

   Rule AssignmentOperator() {
      return this.Sequence(this.Ch(':'), this.Ch('='), new Object[0]);
   }

   Rule LenAssignment() {
      return this.Sequence(this.LobELenVar(), this.WhiteSpace(), new Object[]{this.AssignmentOperator(), this.WhiteSpace(), this.LobLen()});
   }

   Rule LobAssignment() {
      return this.Sequence(this.LobBuffer(), this.WhiteSpace(), new Object[]{this.AssignmentOperator(), this.WhiteSpace(), this.FirstOf(this.BlobContent(), this.ClobContent(), new Object[0])});
   }

   Rule LobBuffer() {
      return this.VarName();
   }

   Rule LobColumn() {
      return this.Identifier();
   }

   Rule BlobContent() {
      return this.HexValue();
   }

   Rule ClobContent() {
      return this.Sequence(this.Ch('\''), this.Escaped("'"), new Object[]{this.Ch('\'')});
   }

   Rule LobTarget() {
      return this.VarName();
   }

   Rule LobLen() {
      return this.NaturalNumber();
   }

   Rule LobOffset() {
      return this.NaturalNumber();
   }

   Rule LobELenVar() {
      return this.VarName();
   }

   Rule DbmsLob() {
      return this.Sequence(this.IgnoreCase("DBMS"), this.Ch('_'), new Object[]{this.IgnoreCase("LOB")});
   }

   Rule LobEraseFuncName() {
      return this.Sequence(this.DbmsLob(), this.Ch('.'), new Object[]{this.IgnoreCase("ERASE")});
   }

   Rule LobTrimFuncName() {
      return this.Sequence(this.DbmsLob(), this.Ch('.'), new Object[]{this.IgnoreCase("TRIM")});
   }

   Rule LobWriteFuncName() {
      return this.Sequence(this.DbmsLob(), this.Ch('.'), new Object[]{this.IgnoreCase("WRITE")});
   }

   Rule ArgSeparator() {
      return this.Sequence(this.Ch(','), this.WhiteSpace(), new Object[0]);
   }

   Rule LobEraseFunc() {
      return this.Sequence(this.LobEraseFuncName(), this.Open(), new Object[]{this.LobTarget(), this.ArgSeparator(), this.LobELenVar(), this.ArgSeparator(), this.LobOffset(), this.Close()});
   }

   Rule LobTrimFunc() {
      return this.Sequence(this.LobTrimFuncName(), this.Open(), new Object[]{this.LobTarget(), this.ArgSeparator(), this.LobLen(), this.Close()});
   }

   Rule LobWriteFunc() {
      return this.Sequence(this.LobWriteFuncName(), this.Open(), new Object[]{this.LobTarget(), this.ArgSeparator(), this.LobLen(), this.ArgSeparator(), this.LobOffset(), this.ArgSeparator(), this.LobBuffer(), this.Close()});
   }

   Rule ColumnIntoValue() {
      return this.Sequence(this.LobColumn(), this.WhiteSpace(), new Object[]{this.IgnoreCase("INTO"), this.WhiteSpace(), this.LobTarget()});
   }

   Rule SelectForUpdate() {
      return this.Sequence(this.IgnoreCase("SELECT"), this.WhiteSpace(), new Object[]{this.ColumnIntoValue(), this.WhiteSpace(), this.IgnoreCase("FROM"), this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.WhiteSpace(), this.WhereClause(), this.WhiteSpace(), this.IgnoreCase("FOR"), this.WhiteSpace(), this.IgnoreCase("UPDATE")});
   }

   Rule EraseBlock() {
      return this.Sequence(this.LenAssignment(), this.Semicolon(), new Object[]{this.WhiteSpace(), this.LobEraseFunc()});
   }

   Rule TrimBlock() {
      return this.LobTrimFunc();
   }

   Rule WriteBlock() {
      return this.Sequence(this.LobAssignment(), this.Semicolon(), new Object[]{this.WhiteSpace(), this.LobWriteFunc()});
   }

   Rule LobOperationBlock() {
      return this.Sequence(this.IgnoreCase("BEGIN"), this.WhiteSpace(), new Object[]{this.SelectForUpdate(), this.Semicolon(), this.WhiteSpace(), this.FirstOf(this.EraseBlock(), this.TrimBlock(), new Object[]{this.WriteBlock()}), this.Semicolon(), this.WhiteSpace(), this.IgnoreCase("END")});
   }

   Rule LobOperation() {
      return this.Sequence(this.WhiteSpace(), this.Declare(), new Object[]{this.WhiteSpace(), this.LobOperationBlock(), this.Semicolon(), this.WhiteSpace()});
   }
}
