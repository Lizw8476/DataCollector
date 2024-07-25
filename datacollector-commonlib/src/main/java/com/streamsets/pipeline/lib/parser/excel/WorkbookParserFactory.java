package com.streamsets.pipeline.lib.parser.excel;

import com.streamsets.pipeline.config.ExcelHeader;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.jetbrains.annotations.NotNull;

public class WorkbookParserFactory extends DataParserFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES;

   public WorkbookParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return this.createParser(is, offset);
   }

   private @NotNull DataParser createParser(InputStream is, String offset) throws DataParserException {
      Workbook workbook = this.open(is);
      WorkbookParserSettings workbookSettings = WorkbookParserSettings.builder().withSheets((List)this.getSettings().getConfig("sheets")).withHeader((ExcelHeader)this.getSettings().getMode(ExcelHeader.class)).withSkipCellsWithNoHeader((Boolean)this.getSettings().getConfig("skipsCellsWithNoHeader")).withIncludeCellsWithEmptyValue((Boolean)this.getSettings().getConfig("includeCellsWithEmptyValue")).build();
      return new WorkbookParser(workbookSettings, this.getSettings().getContext(), workbook, offset);
   }

   private Workbook open(InputStream is) throws DataParserException {
      try {
         return WorkbookFactory.create(is);
      } catch (IOException var3) {
         throw new DataParserException(Errors.EXCEL_PARSER_01, new Object[]{var3});
      } catch (EncryptedDocumentException var4) {
         throw new DataParserException(Errors.EXCEL_PARSER_03, new Object[]{var4});
      }
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new DataParserException(Errors.EXCEL_PARSER_00, new Object[0]);
   }

   static {
      CONFIGS.put("sheets", Collections.emptyList());
      CONFIGS.put("skipsCellsWithNoHeader", false);
      CONFIGS.put("includeCellsWithEmptyValue", false);
      MODES = Collections.singleton(ExcelHeader.class);
   }
}
