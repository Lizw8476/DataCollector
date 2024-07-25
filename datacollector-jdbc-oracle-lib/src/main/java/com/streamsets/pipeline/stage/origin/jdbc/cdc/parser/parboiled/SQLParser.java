package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

import org.parboiled.BaseParser;
import org.parboiled.Rule;
import org.parboiled.annotations.BuildParseTree;

@BuildParseTree
public class SQLParser extends BaseParser {
   public Rule Insert() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("INSERT"), new Object[]{this.WhiteSpace(), this.IgnoreCase("INTO"), this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.WhiteSpace(), this.Ch('('), this.WhiteSpace(), this.Column(), this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Ch(','), new Object[]{this.WhiteSpace(), this.Column()})), this.WhiteSpace(), this.Ch(')'), this.WhiteSpace(), this.IgnoreCase("VALUES"), this.WhiteSpace(), this.Ch('('), this.WhiteSpace(), this.Value(), this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Ch(','), new Object[]{this.WhiteSpace(), this.Value()})), this.Ch(')'), this.WhiteSpace()});
   }

   public Rule Update() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("UPDATE"), new Object[]{this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.Alias(), this.WhiteSpace(), this.IgnoreCase("SET"), this.Assignment(), this.ZeroOrMore(this.Assignments(",")), this.WhiteSpace(), this.WhereClause()});
   }

   public Rule Delete() {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase("DELETE"), new Object[]{this.WhiteSpace(), this.IgnoreCase("FROM"), this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.Alias(), this.WhiteSpace(), this.WhereClause()});
   }

   public Rule Schema() {
      return this.Identifier();
   }

   public Rule Table() {
      return this.Identifier();
   }

   public Rule Alias() {
      return this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Sequence(this.TestNot(this.IgnoreCase("SET")), this.TestNot(this.IgnoreCase("WHERE")), new Object[]{this.TestNot('(')}), new Object[]{this.OneOrMore(this.FirstOf(this.CharRange('A', 'Z'), this.CharRange('a', 'z'), new Object[0])), this.WhiteSpace()}));
   }

   public Rule Column() {
      return this.FirstOf(this.IgnoreCase("ROWID"), this.Identifier(), new Object[0]);
   }

   public Rule ColumnQualified() {
      return this.FirstOf(this.Sequence(this.OneOrMore(this.FirstOf(this.CharRange('A', 'Z'), this.CharRange('a', 'z'), new Object[0])), this.Ch('.'), new Object[]{this.Column()}), this.Column(), new Object[0]);
   }

   public Rule Value() {
      return this.ValueFlavor();
   }

   public Rule ValueFlavor() {
      return this.FirstOf(this.EmptyFunction(), this.Function(), new Object[]{this.ScalarValue()});
   }

   public Rule Identifier() {
      return this.Sequence('"', this.Escaped("\""), new Object[]{'"'});
   }

   public Rule EmptyFunction() {
      return this.Sequence(this.Name(), this.Ch('('), new Object[]{this.Ch(')')});
   }

   public Rule Function() {
      return this.Sequence(this.Name(), this.Ch('('), new Object[]{this.Sequence(this.ValueFlavor(), this.ZeroOrMore(this.Sequence(this.WhiteSpace(), this.Ch(','), new Object[]{this.WhiteSpace(), this.ValueFlavor()})), new Object[0]), this.Ch(')')});
   }

   public Rule ScalarValue() {
      return this.FirstOf(this.IgnoreCase("NULL"), this.Sequence('\'', this.Escaped("'"), new Object[]{'\''}), new Object[]{this.Escaped("'")});
   }

   public Rule Name() {
      return this.OneOrMore(this.FirstOf(this.CharRange('0', '9'), this.CharRange('A', 'Z'), new Object[]{this.CharRange('a', 'z'), this.Ch('_')}));
   }

   public Rule Assignment() {
      return this.Sequence(this.WhiteSpace(), this.ColumnQualified(), new Object[]{this.WhiteSpace(), this.FirstOf(this.Ch('='), this.IgnoreCase("IS"), new Object[0]), this.WhiteSpace(), this.Value(), this.WhiteSpace()});
   }

   public Rule Assignments(String delimiter) {
      return this.Sequence(this.WhiteSpace(), this.IgnoreCase(delimiter), new Object[]{this.WhiteSpace(), this.Assignment()});
   }

   public Rule WhereClause() {
      return this.Optional(this.Sequence(this.IgnoreCase("WHERE"), this.Assignment(), new Object[]{this.ZeroOrMore(this.Assignments("AND"))}));
   }

   public Rule Escaped(String string) {
      return this.ZeroOrMore(this.FirstOf(this.Sequence(this.String("'"), string, new Object[0]), this.Sequence(this.TestNot(this.AnyOf(string)), ANY, new Object[0]), new Object[0])).suppressSubnodes();
   }

   public Rule WhiteSpace() {
      return this.ZeroOrMore(this.AnyOf(new char[]{' ', '\n', '\t', '\r', '\f'}));
   }

   public Rule LobOperation() {
      return this.Sequence(this.WhiteSpace(), this.LobOperationBlock(), new Object[]{this.WhiteSpace()});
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

   Rule LobELen() {
      return this.VarName();
   }

   Rule DbmsLob() {
      return this.Sequence(this.IgnoreCase("DBMS"), this.Ch('_'), new Object[]{this.IgnoreCase("LOB")});
   }

   Rule LobEraseFunctionName() {
      return this.Sequence(this.DbmsLob(), this.Ch('.'), new Object[]{this.IgnoreCase("ERASE")});
   }

   Rule LobTrimFunctionName() {
      return this.Sequence(this.DbmsLob(), this.Ch('.'), new Object[]{this.IgnoreCase("TRIM")});
   }

   Rule LobWriteFunctionName() {
      return this.Sequence(this.DbmsLob(), this.Ch('.'), new Object[]{this.IgnoreCase("WRITE")});
   }

   Rule ArgSeparator() {
      return this.Sequence(this.Ch(','), this.WhiteSpace(), new Object[0]);
   }

   Rule LobEraseFunc() {
      return this.Sequence(this.LobEraseFunctionName(), this.Open(), new Object[]{this.LobTarget(), this.ArgSeparator(), this.LobELen(), this.ArgSeparator(), this.LobOffset(), this.Close()});
   }

   Rule LobTrimFunc() {
      return this.Sequence(this.LobTrimFunctionName(), this.Open(), new Object[]{this.LobTarget(), this.ArgSeparator(), this.LobLen(), this.Close()});
   }

   Rule LobWriteFunc() {
      return this.Sequence(this.LobWriteFunctionName(), this.Open(), new Object[]{this.LobTarget(), this.ArgSeparator(), this.LobLen(), this.ArgSeparator(), this.LobOffset(), this.ArgSeparator(), this.LobBuffer(), this.Close()});
   }

   Rule ColumnIntoValue() {
      return this.Sequence(this.LobColumn(), this.WhiteSpace(), new Object[]{this.IgnoreCase("INTO"), this.WhiteSpace(), this.LobTarget()});
   }

   Rule SelectForUpdate() {
      return this.Sequence(this.IgnoreCase("SELECT"), this.WhiteSpace(), new Object[]{this.ColumnIntoValue(), this.WhiteSpace(), this.IgnoreCase("FROM"), this.WhiteSpace(), this.Schema(), this.Ch('.'), this.Table(), this.WhiteSpace(), this.WhereClause(), this.WhiteSpace(), this.IgnoreCase("FOR"), this.WhiteSpace(), this.IgnoreCase("UPDATE")});
   }

   Rule EraseBlock() {
      return this.LobEraseFunc();
   }

   Rule TrimBlock() {
      return this.LobTrimFunc();
   }

   Rule WriteBlock() {
      return this.Sequence(this.LobAssignment(), this.Semicolon(), new Object[]{this.WhiteSpace(), this.LobWriteFunc()});
   }

   Rule LobOperationBlock() {
      return this.Sequence(this.WhiteSpace(), this.FirstOf(this.EraseBlock(), this.TrimBlock(), new Object[]{this.WriteBlock()}), new Object[]{this.Semicolon(), this.WhiteSpace()});
   }
}
