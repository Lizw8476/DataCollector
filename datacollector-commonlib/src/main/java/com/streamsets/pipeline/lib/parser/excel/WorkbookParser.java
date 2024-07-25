package com.streamsets.pipeline.lib.parser.excel;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.config.ExcelHeader;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Row.MissingCellPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static java.util.stream.Collectors.toList;

public class WorkbookParser extends AbstractDataParser {
   private static Logger LOG = LoggerFactory.getLogger(WorkbookParser.class);
   private final WorkbookParserSettings settings;
   private final ProtoConfigurableEntity.Context context;
   private final Workbook workbook;
   private final ListIterator rowIterator;
   private String offset;
   private boolean eof;
   private FormulaEvaluator evaluator;
   private String currentSheet;
   private HashMap headers;

   public WorkbookParser(WorkbookParserSettings settings, ProtoConfigurableEntity.Context context, Workbook workbook, String offsetId) throws DataParserException {
      this.settings = (WorkbookParserSettings)Objects.requireNonNull(settings);
      this.context = (ProtoConfigurableEntity.Context)Objects.requireNonNull(context);
      this.workbook = (Workbook)Objects.requireNonNull(workbook);
      this.rowIterator = iterate(this.workbook);
      this.offset = (String)Objects.requireNonNull(offsetId);
      this.evaluator = workbook.getCreationHelper().createFormulaEvaluator();
      this.currentSheet = null;
      if (!this.rowIterator.hasNext()) {
         throw new DataParserException(Errors.EXCEL_PARSER_04, new Object[0]);
      } else {
         this.headers = new HashMap();
         Sheet sheet;
         int s;
         int r;
         int c;
         Cell cell;
         if (settings.getHeader() == ExcelHeader.WITH_HEADER) {
            for(s = 0; s < workbook.getNumberOfSheets(); ++s) {
               sheet = workbook.getSheetAt(s);
               String sheetName = sheet.getSheetName();
               if (!settings.getSheets().isEmpty() && !settings.getSheets().contains(sheetName)) {
                  LOG.debug("Skipping sheet '{}'", sheetName);
               } else if (!sheet.rowIterator().hasNext()) {
                  this.headers.put(sheetName, Collections.emptyList());
               } else {
                  Row hdrRow = (Row)sheet.rowIterator().next();
                  List sheetHeaders = new ArrayList();

                  for(r = 0; r < hdrRow.getFirstCellNum(); ++r) {
                     sheetHeaders.add(null);
                  }

                  HashSet sheetHeaderNames = new HashSet();

                  for(c = hdrRow.getFirstCellNum(); c < hdrRow.getLastCellNum(); ++c) {
                     cell = hdrRow.getCell(c, MissingCellPolicy.RETURN_BLANK_AS_NULL);

                     try {
                        if (cell == null) {
                           sheetHeaders.add(null);
                        } else {
                           String cellValue = Cells.parseCell(cell, this.evaluator).getValue().toString();
                           if (cellValue != null && sheetHeaderNames.contains(cellValue)) {
                              if (!(context instanceof Stage.Context)) {
                                 throw new DataParserException(Errors.EXCEL_PARSER_08, new Object[]{cellValue});
                              }

                              ((Stage.Context)context).reportError(Errors.EXCEL_PARSER_07, new Object[]{cellValue});
                           }

                           sheetHeaderNames.add(cellValue);
                           sheetHeaders.add(Cells.parseCell(cell, this.evaluator));
                        }
                     } catch (ExcelUnsupportedCellTypeException var14) {
                        throw new DataParserException(Errors.EXCEL_PARSER_05, new Object[]{cell.getCellType()});
                     }
                  }

                  this.headers.put(sheetName, sheetHeaders);
               }
            }
         }

         if (settings.shouldIncludeCellsWithEmptyValue()) {
            int lenghtRow = 0;

            for(s = 0; s < workbook.getNumberOfSheets(); ++s) {
               sheet = workbook.getSheetAt(s);
               int startRow = sheet.getFirstRowNum();
               if (settings.getHeader() == ExcelHeader.WITH_HEADER) {
                  lenghtRow = sheet.getRow(startRow).getLastCellNum();
                  ++startRow;
               }

               for(r = startRow; r <= sheet.getLastRowNum(); ++r) {
                  Row actualRow = sheet.getRow(r);
                  if (actualRow != null) {
                     for(c = actualRow.getFirstCellNum(); c < actualRow.getLastCellNum(); ++c) {
                        cell = actualRow.getCell(c, MissingCellPolicy.RETURN_NULL_AND_BLANK);
                        if (cell == null) {
                           actualRow.createCell(c);
                        }
                     }

                     lenghtRow = Math.max(lenghtRow, actualRow.getLastCellNum());

                     while(actualRow.getLastCellNum() < lenghtRow) {
                        actualRow.createCell(actualRow.getLastCellNum());
                     }
                  }
               }
            }
         }

         Offsets.parse(offsetId).ifPresent((offset) -> {
            String startSheetName = offset.getSheetName();
            int startRowNum = offset.getRowNum();

            while(this.rowIterator.hasNext()) {
               Row row = (Row)this.rowIterator.next();
               int rowNum = row.getRowNum();
               String sheetName = row.getSheet().getSheetName();
               if (startSheetName.equals(sheetName) && rowNum >= startRowNum) {
                  if (this.rowIterator.hasPrevious()) {
                     row = (Row)this.rowIterator.previous();
                     this.currentSheet = row.getRowNum() == row.getSheet().getFirstRowNum() ? null : row.getSheet().getSheetName();
                  } else {
                     this.currentSheet = null;
                  }
                  break;
               }
            }

         });
      }
   }

   private static ListIterator<Row> iterate(Workbook workbook) {
      return stream(workbook).flatMap(WorkbookParser::stream).collect(toList()).listIterator();
   }

   private static <T> Stream<T> stream(Iterable<T> it) {
      return StreamSupport.stream(it.spliterator(), false);
   }

   public Record parse() throws DataParserException {
      if (!this.rowIterator.hasNext()) {
         this.eof = true;
         return null;
      } else {
         Row currentRow;
         for(currentRow = (Row)this.rowIterator.next(); this.shouldSkipRow(currentRow); currentRow = (Row)this.rowIterator.next()) {
            if (!this.rowIterator.hasNext()) {
               this.eof = true;
               return null;
            }
         }

         if (this.currentSheet == null || !this.currentSheet.equals(currentRow.getSheet().getSheetName())) {
            this.currentSheet = currentRow.getSheet().getSheetName();
            if (this.settings.getHeader() == ExcelHeader.WITH_HEADER || this.settings.getHeader() == ExcelHeader.IGNORE_HEADER) {
               if (!this.rowIterator.hasNext()) {
                  this.eof = true;
                  return null;
               }

               currentRow = (Row)this.rowIterator.next();
            }
         }

         this.offset = Offsets.offsetOf(currentRow);
         Record record = this.context.createRecord(this.offset);
         this.updateRecordWithCellValues(currentRow, record);
         return record;
      }
   }

   public String getOffset() {
      return this.eof ? "-1" : this.offset;
   }

   public void close() throws IOException {
      this.workbook.close();
   }

   private boolean shouldSkipRow(Row row) {
      if (!this.settings.getSheets().isEmpty() && !this.settings.getSheets().contains(row.getSheet().getSheetName())) {
         return true;
      } else {
         boolean isBlank = true;

         for(int columnNum = row.getFirstCellNum(); columnNum < row.getLastCellNum(); ++columnNum) {
            Cell c = row.getCell(columnNum);
            isBlank = isBlank && (c == null || c.getCellType() == CellType.BLANK);
            if (!isBlank) {
               break;
            }
         }

         return isBlank;
      }
   }

   private void updateRecordWithCellValues(Row row, Record record) throws DataParserException {
      LinkedHashMap output = new LinkedHashMap();
      String sheetName = row.getSheet().getSheetName();
      Set unsupportedCellTypes = new HashSet();

      for(int columnNum = row.getFirstCellNum(); columnNum < row.getLastCellNum(); ++columnNum) {
         String columnHeader;
         if (this.headers.isEmpty()) {
            columnHeader = String.valueOf(columnNum);
         } else if (columnNum < ((List)this.headers.get(sheetName)).size() && ((List)this.headers.get(sheetName)).get(columnNum) != null) {
            columnHeader = ((Field)((List)this.headers.get(sheetName)).get(columnNum)).getValueAsString();
         } else {
            if (this.settings.shouldSkipCellsWithNoHeader()) {
               continue;
            }

            columnHeader = String.valueOf(columnNum);
         }

         Cell cell = row.getCell(columnNum, MissingCellPolicy.CREATE_NULL_AS_BLANK);

         try {
            output.put(columnHeader, Cells.parseCell(cell, this.evaluator));
         } catch (ExcelUnsupportedCellTypeException var10) {
            output.put(columnHeader, Cells.parseCellAsString(cell));
            unsupportedCellTypes.add(var10.getCellType().name());
         }
      }

      Record.Header hdr = record.getHeader();
      hdr.setAttribute("worksheet", row.getSheet().getSheetName());
      hdr.setAttribute("row", Integer.toString(row.getRowNum()));
      hdr.setAttribute("firstCol", Integer.toString(row.getFirstCellNum()));
      hdr.setAttribute("lastCol", Integer.toString(row.getLastCellNum()));
      record.set(Field.createListMap(output));
      if (unsupportedCellTypes.size() > 0) {
         throw new RecoverableDataParserException(record, Errors.EXCEL_PARSER_05, new Object[]{StringUtils.join(unsupportedCellTypes, ", ")});
      }
   }
}
