package com.streamsets.pipeline.lib.jdbc;

import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.NClob;
import java.sql.Ref;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLType;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Map;
import org.jetbrains.annotations.NotNull;

public class ManagedResultSet implements ResultSet {
   private Statement statement;
   private ResultSet resultSet;

   public ManagedResultSet(Statement statement, @NotNull ResultSet resultSet) {
      this.statement = statement;
      this.resultSet = resultSet;
   }

   public ResultSet getResultSet() throws SQLException {
      this.checkResultSetState();
      return this.resultSet;
   }

   public Statement getStatement() throws SQLException {
      return this.getResultSet().getStatement();
   }

   public boolean next() throws SQLException {
      return this.getResultSet().next();
   }

   public void close() throws SQLException {
      if (this.resultSet != null) {
         boolean closed = false;

         try {
            closed = this.resultSet.isClosed();
         } catch (Exception var7) {
            closed = true;
         }

         if (!closed) {
            this.resultSet.close();
         }
      }

      Statement statementToClose = null;

      try {
         statementToClose = this.resultSet.getStatement();
      } catch (Exception var6) {
      }

      boolean closed;
      if (statementToClose != null) {
         closed = false;

         try {
            closed = this.resultSet.getStatement().isClosed();
         } catch (Exception var5) {
            closed = true;
         }

         if (!closed) {
            this.resultSet.getStatement().close();
         }
      }

      if (this.statement != null) {
         closed = false;

         try {
            closed = this.statement.isClosed();
         } catch (Exception var4) {
            closed = true;
         }

         if (!closed) {
            this.statement.close();
         }
      }

      this.resultSet = null;
      this.statement = null;
   }

   public boolean wasNull() throws SQLException {
      return this.getResultSet().wasNull();
   }

   public String getString(int columnIndex) throws SQLException {
      return this.getResultSet().getString(columnIndex);
   }

   public boolean getBoolean(int columnIndex) throws SQLException {
      return this.getResultSet().getBoolean(columnIndex);
   }

   public byte getByte(int columnIndex) throws SQLException {
      return this.getResultSet().getByte(columnIndex);
   }

   public short getShort(int columnIndex) throws SQLException {
      return this.getResultSet().getShort(columnIndex);
   }

   public int getInt(int columnIndex) throws SQLException {
      return this.getResultSet().getInt(columnIndex);
   }

   public long getLong(int columnIndex) throws SQLException {
      return this.getResultSet().getLong(columnIndex);
   }

   public float getFloat(int columnIndex) throws SQLException {
      return this.getResultSet().getFloat(columnIndex);
   }

   public double getDouble(int columnIndex) throws SQLException {
      return this.getResultSet().getDouble(columnIndex);
   }

   public BigDecimal getBigDecimal(int columnIndex, int scale) throws SQLException {
      return this.getResultSet().getBigDecimal(columnIndex, scale);
   }

   public byte[] getBytes(int columnIndex) throws SQLException {
      return this.getResultSet().getBytes(columnIndex);
   }

   public Date getDate(int columnIndex) throws SQLException {
      return this.getResultSet().getDate(columnIndex);
   }

   public Time getTime(int columnIndex) throws SQLException {
      return this.getResultSet().getTime(columnIndex);
   }

   public Timestamp getTimestamp(int columnIndex) throws SQLException {
      return this.getResultSet().getTimestamp(columnIndex);
   }

   public InputStream getAsciiStream(int columnIndex) throws SQLException {
      return this.getResultSet().getAsciiStream(columnIndex);
   }

   public InputStream getUnicodeStream(int columnIndex) throws SQLException {
      return this.getResultSet().getUnicodeStream(columnIndex);
   }

   public InputStream getBinaryStream(int columnIndex) throws SQLException {
      return this.getResultSet().getBinaryStream(columnIndex);
   }

   public String getString(String columnLabel) throws SQLException {
      return this.getResultSet().getString(columnLabel);
   }

   public boolean getBoolean(String columnLabel) throws SQLException {
      return this.getResultSet().getBoolean(columnLabel);
   }

   public byte getByte(String columnLabel) throws SQLException {
      return this.getResultSet().getByte(columnLabel);
   }

   public short getShort(String columnLabel) throws SQLException {
      return this.getResultSet().getShort(columnLabel);
   }

   public int getInt(String columnLabel) throws SQLException {
      return this.getResultSet().getInt(columnLabel);
   }

   public long getLong(String columnLabel) throws SQLException {
      return this.getResultSet().getLong(columnLabel);
   }

   public float getFloat(String columnLabel) throws SQLException {
      return this.getResultSet().getFloat(columnLabel);
   }

   public double getDouble(String columnLabel) throws SQLException {
      return this.getResultSet().getDouble(columnLabel);
   }

   public BigDecimal getBigDecimal(String columnLabel, int scale) throws SQLException {
      return this.getResultSet().getBigDecimal(columnLabel, scale);
   }

   public byte[] getBytes(String columnLabel) throws SQLException {
      return this.getResultSet().getBytes(columnLabel);
   }

   public Date getDate(String columnLabel) throws SQLException {
      return this.getResultSet().getDate(columnLabel);
   }

   public Time getTime(String columnLabel) throws SQLException {
      return this.getResultSet().getTime(columnLabel);
   }

   public Timestamp getTimestamp(String columnLabel) throws SQLException {
      return this.getResultSet().getTimestamp(columnLabel);
   }

   public InputStream getAsciiStream(String columnLabel) throws SQLException {
      return this.getResultSet().getAsciiStream(columnLabel);
   }

   public InputStream getUnicodeStream(String columnLabel) throws SQLException {
      return this.getResultSet().getUnicodeStream(columnLabel);
   }

   public InputStream getBinaryStream(String columnLabel) throws SQLException {
      return this.getResultSet().getBinaryStream(columnLabel);
   }

   public SQLWarning getWarnings() throws SQLException {
      return this.getResultSet().getWarnings();
   }

   public void clearWarnings() throws SQLException {
      this.getResultSet().clearWarnings();
   }

   public String getCursorName() throws SQLException {
      return this.getResultSet().getCursorName();
   }

   public ResultSetMetaData getMetaData() throws SQLException {
      return this.getResultSet().getMetaData();
   }

   public Object getObject(int columnIndex) throws SQLException {
      return this.getResultSet().getObject(columnIndex);
   }

   public Object getObject(String columnLabel) throws SQLException {
      return this.getResultSet().getObject(columnLabel);
   }

   public int findColumn(String columnLabel) throws SQLException {
      return this.getResultSet().findColumn(columnLabel);
   }

   public Reader getCharacterStream(int columnIndex) throws SQLException {
      return this.getResultSet().getCharacterStream(columnIndex);
   }

   public Reader getCharacterStream(String columnLabel) throws SQLException {
      return this.getResultSet().getCharacterStream(columnLabel);
   }

   public BigDecimal getBigDecimal(int columnIndex) throws SQLException {
      return this.getResultSet().getBigDecimal(columnIndex);
   }

   public BigDecimal getBigDecimal(String columnLabel) throws SQLException {
      return this.getResultSet().getBigDecimal(columnLabel);
   }

   public boolean isBeforeFirst() throws SQLException {
      return this.getResultSet().isBeforeFirst();
   }

   public boolean isAfterLast() throws SQLException {
      return this.getResultSet().isAfterLast();
   }

   public boolean isFirst() throws SQLException {
      return this.getResultSet().isFirst();
   }

   public boolean isLast() throws SQLException {
      return this.getResultSet().isLast();
   }

   public void beforeFirst() throws SQLException {
      this.getResultSet().beforeFirst();
   }

   public void afterLast() throws SQLException {
      this.getResultSet().afterLast();
   }

   public boolean first() throws SQLException {
      return this.getResultSet().first();
   }

   public boolean last() throws SQLException {
      return this.getResultSet().last();
   }

   public int getRow() throws SQLException {
      return this.getResultSet().getRow();
   }

   public boolean absolute(int row) throws SQLException {
      return this.getResultSet().absolute(row);
   }

   public boolean relative(int rows) throws SQLException {
      return this.getResultSet().relative(rows);
   }

   public boolean previous() throws SQLException {
      return this.getResultSet().previous();
   }

   public void setFetchDirection(int direction) throws SQLException {
      this.getResultSet().setFetchDirection(direction);
   }

   public int getFetchDirection() throws SQLException {
      return this.getResultSet().getFetchDirection();
   }

   public void setFetchSize(int rows) throws SQLException {
      this.getResultSet().setFetchSize(rows);
   }

   public int getFetchSize() throws SQLException {
      return this.getResultSet().getFetchSize();
   }

   public int getType() throws SQLException {
      return this.getResultSet().getType();
   }

   public int getConcurrency() throws SQLException {
      return this.getResultSet().getConcurrency();
   }

   public boolean rowUpdated() throws SQLException {
      return this.getResultSet().rowUpdated();
   }

   public boolean rowInserted() throws SQLException {
      return this.getResultSet().rowInserted();
   }

   public boolean rowDeleted() throws SQLException {
      return this.getResultSet().rowDeleted();
   }

   public void updateNull(int columnIndex) throws SQLException {
      this.getResultSet().updateNull(columnIndex);
   }

   public void updateBoolean(int columnIndex, boolean x) throws SQLException {
      this.getResultSet().updateBoolean(columnIndex, x);
   }

   public void updateByte(int columnIndex, byte x) throws SQLException {
      this.getResultSet().updateByte(columnIndex, x);
   }

   public void updateShort(int columnIndex, short x) throws SQLException {
      this.getResultSet().updateShort(columnIndex, x);
   }

   public void updateInt(int columnIndex, int x) throws SQLException {
      this.getResultSet().updateInt(columnIndex, x);
   }

   public void updateLong(int columnIndex, long x) throws SQLException {
      this.getResultSet().updateLong(columnIndex, x);
   }

   public void updateFloat(int columnIndex, float x) throws SQLException {
      this.getResultSet().updateFloat(columnIndex, x);
   }

   public void updateDouble(int columnIndex, double x) throws SQLException {
      this.getResultSet().updateDouble(columnIndex, x);
   }

   public void updateBigDecimal(int columnIndex, BigDecimal x) throws SQLException {
      this.getResultSet().updateBigDecimal(columnIndex, x);
   }

   public void updateString(int columnIndex, String x) throws SQLException {
      this.getResultSet().updateString(columnIndex, x);
   }

   public void updateBytes(int columnIndex, byte[] x) throws SQLException {
      this.getResultSet().updateBytes(columnIndex, x);
   }

   public void updateDate(int columnIndex, Date x) throws SQLException {
      this.getResultSet().updateDate(columnIndex, x);
   }

   public void updateTime(int columnIndex, Time x) throws SQLException {
      this.getResultSet().updateTime(columnIndex, x);
   }

   public void updateTimestamp(int columnIndex, Timestamp x) throws SQLException {
      this.getResultSet().updateTimestamp(columnIndex, x);
   }

   public void updateAsciiStream(int columnIndex, InputStream x, int length) throws SQLException {
      this.getResultSet().updateAsciiStream(columnIndex, x, length);
   }

   public void updateBinaryStream(int columnIndex, InputStream x, int length) throws SQLException {
      this.getResultSet().updateBinaryStream(columnIndex, x, length);
   }

   public void updateCharacterStream(int columnIndex, Reader x, int length) throws SQLException {
      this.getResultSet().updateCharacterStream(columnIndex, x, length);
   }

   public void updateObject(int columnIndex, Object x, int scaleOrLength) throws SQLException {
      this.getResultSet().updateObject(columnIndex, x, scaleOrLength);
   }

   public void updateObject(int columnIndex, Object x) throws SQLException {
      this.getResultSet().updateObject(columnIndex, x);
   }

   public void updateNull(String columnLabel) throws SQLException {
      this.getResultSet().updateNull(columnLabel);
   }

   public void updateBoolean(String columnLabel, boolean x) throws SQLException {
      this.getResultSet().updateBoolean(columnLabel, x);
   }

   public void updateByte(String columnLabel, byte x) throws SQLException {
      this.getResultSet().updateByte(columnLabel, x);
   }

   public void updateShort(String columnLabel, short x) throws SQLException {
      this.getResultSet().updateShort(columnLabel, x);
   }

   public void updateInt(String columnLabel, int x) throws SQLException {
      this.getResultSet().updateInt(columnLabel, x);
   }

   public void updateLong(String columnLabel, long x) throws SQLException {
      this.getResultSet().updateLong(columnLabel, x);
   }

   public void updateFloat(String columnLabel, float x) throws SQLException {
      this.getResultSet().updateFloat(columnLabel, x);
   }

   public void updateDouble(String columnLabel, double x) throws SQLException {
      this.getResultSet().updateDouble(columnLabel, x);
   }

   public void updateBigDecimal(String columnLabel, BigDecimal x) throws SQLException {
      this.getResultSet().updateBigDecimal(columnLabel, x);
   }

   public void updateString(String columnLabel, String x) throws SQLException {
      this.getResultSet().updateString(columnLabel, x);
   }

   public void updateBytes(String columnLabel, byte[] x) throws SQLException {
      this.getResultSet().updateBytes(columnLabel, x);
   }

   public void updateDate(String columnLabel, Date x) throws SQLException {
      this.getResultSet().updateDate(columnLabel, x);
   }

   public void updateTime(String columnLabel, Time x) throws SQLException {
      this.getResultSet().updateTime(columnLabel, x);
   }

   public void updateTimestamp(String columnLabel, Timestamp x) throws SQLException {
      this.getResultSet().updateTimestamp(columnLabel, x);
   }

   public void updateAsciiStream(String columnLabel, InputStream x, int length) throws SQLException {
      this.getResultSet().updateAsciiStream(columnLabel, x, length);
   }

   public void updateBinaryStream(String columnLabel, InputStream x, int length) throws SQLException {
      this.getResultSet().updateBinaryStream(columnLabel, x, length);
   }

   public void updateCharacterStream(String columnLabel, Reader reader, int length) throws SQLException {
      this.getResultSet().updateCharacterStream(columnLabel, reader, length);
   }

   public void updateObject(String columnLabel, Object x, int scaleOrLength) throws SQLException {
      this.getResultSet().updateObject(columnLabel, x, scaleOrLength);
   }

   public void updateObject(String columnLabel, Object x) throws SQLException {
      this.getResultSet().updateObject(columnLabel, x);
   }

   public void insertRow() throws SQLException {
      this.getResultSet().insertRow();
   }

   public void updateRow() throws SQLException {
      this.getResultSet().updateRow();
   }

   public void deleteRow() throws SQLException {
      this.getResultSet().deleteRow();
   }

   public void refreshRow() throws SQLException {
      this.getResultSet().refreshRow();
   }

   public void cancelRowUpdates() throws SQLException {
      this.getResultSet().cancelRowUpdates();
   }

   public void moveToInsertRow() throws SQLException {
      this.getResultSet().moveToInsertRow();
   }

   public void moveToCurrentRow() throws SQLException {
      this.getResultSet().moveToCurrentRow();
   }

   public Object getObject(int columnIndex, Map map) throws SQLException {
      return this.getResultSet().getObject(columnIndex, map);
   }

   public Ref getRef(int columnIndex) throws SQLException {
      return this.getResultSet().getRef(columnIndex);
   }

   public Blob getBlob(int columnIndex) throws SQLException {
      return this.getResultSet().getBlob(columnIndex);
   }

   public Clob getClob(int columnIndex) throws SQLException {
      return this.getResultSet().getClob(columnIndex);
   }

   public Array getArray(int columnIndex) throws SQLException {
      return this.getResultSet().getArray(columnIndex);
   }

   public Object getObject(String columnLabel, Map map) throws SQLException {
      return this.getResultSet().getObject(columnLabel, map);
   }

   public Ref getRef(String columnLabel) throws SQLException {
      return this.getResultSet().getRef(columnLabel);
   }

   public Blob getBlob(String columnLabel) throws SQLException {
      return this.getResultSet().getBlob(columnLabel);
   }

   public Clob getClob(String columnLabel) throws SQLException {
      return this.getResultSet().getClob(columnLabel);
   }

   public Array getArray(String columnLabel) throws SQLException {
      return this.getResultSet().getArray(columnLabel);
   }

   public Date getDate(int columnIndex, Calendar cal) throws SQLException {
      return this.getResultSet().getDate(columnIndex, cal);
   }

   public Date getDate(String columnLabel, Calendar cal) throws SQLException {
      return this.getResultSet().getDate(columnLabel, cal);
   }

   public Time getTime(int columnIndex, Calendar cal) throws SQLException {
      return this.getResultSet().getTime(columnIndex, cal);
   }

   public Time getTime(String columnLabel, Calendar cal) throws SQLException {
      return this.getResultSet().getTime(columnLabel, cal);
   }

   public Timestamp getTimestamp(int columnIndex, Calendar cal) throws SQLException {
      return this.getResultSet().getTimestamp(columnIndex, cal);
   }

   public Timestamp getTimestamp(String columnLabel, Calendar cal) throws SQLException {
      return this.getResultSet().getTimestamp(columnLabel, cal);
   }

   public URL getURL(int columnIndex) throws SQLException {
      return this.getResultSet().getURL(columnIndex);
   }

   public URL getURL(String columnLabel) throws SQLException {
      return this.getResultSet().getURL(columnLabel);
   }

   public void updateRef(int columnIndex, Ref x) throws SQLException {
      this.getResultSet().updateRef(columnIndex, x);
   }

   public void updateRef(String columnLabel, Ref x) throws SQLException {
      this.getResultSet().updateRef(columnLabel, x);
   }

   public void updateBlob(int columnIndex, Blob x) throws SQLException {
      this.getResultSet().updateBlob(columnIndex, x);
   }

   public void updateBlob(String columnLabel, Blob x) throws SQLException {
      this.getResultSet().updateBlob(columnLabel, x);
   }

   public void updateClob(int columnIndex, Clob x) throws SQLException {
      this.getResultSet().updateClob(columnIndex, x);
   }

   public void updateClob(String columnLabel, Clob x) throws SQLException {
      this.getResultSet().updateClob(columnLabel, x);
   }

   public void updateArray(int columnIndex, Array x) throws SQLException {
      this.getResultSet().updateArray(columnIndex, x);
   }

   public void updateArray(String columnLabel, Array x) throws SQLException {
      this.getResultSet().updateArray(columnLabel, x);
   }

   public RowId getRowId(int columnIndex) throws SQLException {
      return this.getResultSet().getRowId(columnIndex);
   }

   public RowId getRowId(String columnLabel) throws SQLException {
      return this.getResultSet().getRowId(columnLabel);
   }

   public void updateRowId(int columnIndex, RowId x) throws SQLException {
      this.getResultSet().updateRowId(columnIndex, x);
   }

   public void updateRowId(String columnLabel, RowId x) throws SQLException {
      this.getResultSet().updateRowId(columnLabel, x);
   }

   public int getHoldability() throws SQLException {
      return this.getResultSet().getHoldability();
   }

   public boolean isClosed() throws SQLException {
      return this.resultSet == null || this.resultSet.isClosed();
   }

   public void updateNString(int columnIndex, String nString) throws SQLException {
      this.getResultSet().updateNString(columnIndex, nString);
   }

   public void updateNString(String columnLabel, String nString) throws SQLException {
      this.getResultSet().updateNString(columnLabel, nString);
   }

   public void updateNClob(int columnIndex, NClob nClob) throws SQLException {
      this.getResultSet().updateNClob(columnIndex, nClob);
   }

   public void updateNClob(String columnLabel, NClob nClob) throws SQLException {
      this.getResultSet().updateNClob(columnLabel, nClob);
   }

   public NClob getNClob(int columnIndex) throws SQLException {
      return this.getResultSet().getNClob(columnIndex);
   }

   public NClob getNClob(String columnLabel) throws SQLException {
      return this.getResultSet().getNClob(columnLabel);
   }

   public SQLXML getSQLXML(int columnIndex) throws SQLException {
      return this.getResultSet().getSQLXML(columnIndex);
   }

   public SQLXML getSQLXML(String columnLabel) throws SQLException {
      return this.getResultSet().getSQLXML(columnLabel);
   }

   public void updateSQLXML(int columnIndex, SQLXML xmlObject) throws SQLException {
      this.getResultSet().updateSQLXML(columnIndex, xmlObject);
   }

   public void updateSQLXML(String columnLabel, SQLXML xmlObject) throws SQLException {
      this.getResultSet().updateSQLXML(columnLabel, xmlObject);
   }

   public String getNString(int columnIndex) throws SQLException {
      return this.getResultSet().getNString(columnIndex);
   }

   public String getNString(String columnLabel) throws SQLException {
      return this.getResultSet().getNString(columnLabel);
   }

   public Reader getNCharacterStream(int columnIndex) throws SQLException {
      return this.getResultSet().getNCharacterStream(columnIndex);
   }

   public Reader getNCharacterStream(String columnLabel) throws SQLException {
      return this.getResultSet().getNCharacterStream(columnLabel);
   }

   public void updateNCharacterStream(int columnIndex, Reader x, long length) throws SQLException {
      this.getResultSet().updateNCharacterStream(columnIndex, x, length);
   }

   public void updateNCharacterStream(String columnLabel, Reader reader, long length) throws SQLException {
      this.getResultSet().updateNCharacterStream(columnLabel, reader, length);
   }

   public void updateAsciiStream(int columnIndex, InputStream x, long length) throws SQLException {
      this.getResultSet().updateAsciiStream(columnIndex, x, length);
   }

   public void updateBinaryStream(int columnIndex, InputStream x, long length) throws SQLException {
      this.getResultSet().updateBinaryStream(columnIndex, x, length);
   }

   public void updateCharacterStream(int columnIndex, Reader x, long length) throws SQLException {
      this.getResultSet().updateCharacterStream(columnIndex, x, length);
   }

   public void updateAsciiStream(String columnLabel, InputStream x, long length) throws SQLException {
      this.getResultSet().updateAsciiStream(columnLabel, x, length);
   }

   public void updateBinaryStream(String columnLabel, InputStream x, long length) throws SQLException {
      this.getResultSet().updateBinaryStream(columnLabel, x, length);
   }

   public void updateCharacterStream(String columnLabel, Reader reader, long length) throws SQLException {
      this.getResultSet().updateCharacterStream(columnLabel, reader, length);
   }

   public void updateBlob(int columnIndex, InputStream inputStream, long length) throws SQLException {
      this.getResultSet().updateBlob(columnIndex, inputStream, length);
   }

   public void updateBlob(String columnLabel, InputStream inputStream, long length) throws SQLException {
      this.getResultSet().updateBlob(columnLabel, inputStream, length);
   }

   public void updateClob(int columnIndex, Reader reader, long length) throws SQLException {
      this.getResultSet().updateClob(columnIndex, reader, length);
   }

   public void updateClob(String columnLabel, Reader reader, long length) throws SQLException {
      this.getResultSet().updateClob(columnLabel, reader, length);
   }

   public void updateNClob(int columnIndex, Reader reader, long length) throws SQLException {
      this.getResultSet().updateNClob(columnIndex, reader, length);
   }

   public void updateNClob(String columnLabel, Reader reader, long length) throws SQLException {
      this.getResultSet().updateNClob(columnLabel, reader, length);
   }

   public void updateNCharacterStream(int columnIndex, Reader x) throws SQLException {
      this.getResultSet().updateNCharacterStream(columnIndex, x);
   }

   public void updateNCharacterStream(String columnLabel, Reader reader) throws SQLException {
      this.getResultSet().updateNCharacterStream(columnLabel, reader);
   }

   public void updateAsciiStream(int columnIndex, InputStream x) throws SQLException {
      this.getResultSet().updateAsciiStream(columnIndex, x);
   }

   public void updateBinaryStream(int columnIndex, InputStream x) throws SQLException {
      this.getResultSet().updateBinaryStream(columnIndex, x);
   }

   public void updateCharacterStream(int columnIndex, Reader x) throws SQLException {
      this.getResultSet().updateCharacterStream(columnIndex, x);
   }

   public void updateAsciiStream(String columnLabel, InputStream x) throws SQLException {
      this.getResultSet().updateAsciiStream(columnLabel, x);
   }

   public void updateBinaryStream(String columnLabel, InputStream x) throws SQLException {
      this.getResultSet().updateBinaryStream(columnLabel, x);
   }

   public void updateCharacterStream(String columnLabel, Reader reader) throws SQLException {
      this.getResultSet().updateCharacterStream(columnLabel, reader);
   }

   public void updateBlob(int columnIndex, InputStream inputStream) throws SQLException {
      this.getResultSet().updateBlob(columnIndex, inputStream);
   }

   public void updateBlob(String columnLabel, InputStream inputStream) throws SQLException {
      this.getResultSet().updateBlob(columnLabel, inputStream);
   }

   public void updateClob(int columnIndex, Reader reader) throws SQLException {
      this.getResultSet().updateClob(columnIndex, reader);
   }

   public void updateClob(String columnLabel, Reader reader) throws SQLException {
      this.getResultSet().updateClob(columnLabel, reader);
   }

   public void updateNClob(int columnIndex, Reader reader) throws SQLException {
      this.getResultSet().updateNClob(columnIndex, reader);
   }

   public void updateNClob(String columnLabel, Reader reader) throws SQLException {
      this.getResultSet().updateNClob(columnLabel, reader);
   }

   public Object getObject(int columnIndex, Class type) throws SQLException {
      return this.getResultSet().getObject(columnIndex, type);
   }

   public Object getObject(String columnLabel, Class type) throws SQLException {
      return this.getResultSet().getObject(columnLabel, type);
   }

   public Object unwrap(Class iface) throws SQLException {
      return this.getResultSet().unwrap(iface);
   }

   public boolean isWrapperFor(Class iface) throws SQLException {
      return this.getResultSet().isWrapperFor(iface);
   }

   public void updateObject(int columnIndex, Object x, SQLType targetSqlType, int scaleOrLength) throws SQLException {
      this.getResultSet().updateObject(columnIndex, x, targetSqlType, scaleOrLength);
   }

   public void updateObject(String columnLabel, Object x, SQLType targetSqlType, int scaleOrLength) throws SQLException {
      this.getResultSet().updateObject(columnLabel, x, targetSqlType, scaleOrLength);
   }

   public void updateObject(int columnIndex, Object x, SQLType targetSqlType) throws SQLException {
      this.getResultSet().updateObject(columnIndex, x, targetSqlType);
   }

   public void updateObject(String columnLabel, Object x, SQLType targetSqlType) throws SQLException {
      this.getResultSet().updateObject(columnLabel, x, targetSqlType);
   }

   void checkResultSetState() throws SQLException {
      if (this.resultSet == null) {
         throw new SQLException("This ResultSet is closed.");
      }
   }
}
