package plsql;

import org.antlr.v4.runtime.tree.ParseTreeListener;

public interface plsqlListener extends ParseTreeListener {
   void enterSwallow_to_semi(plsqlParser.Swallow_to_semiContext var1);

   void exitSwallow_to_semi(plsqlParser.Swallow_to_semiContext var1);

   void enterCompilation_unit(plsqlParser.Compilation_unitContext var1);

   void exitCompilation_unit(plsqlParser.Compilation_unitContext var1);

   void enterSql_script(plsqlParser.Sql_scriptContext var1);

   void exitSql_script(plsqlParser.Sql_scriptContext var1);

   void enterUnit_statement(plsqlParser.Unit_statementContext var1);

   void exitUnit_statement(plsqlParser.Unit_statementContext var1);

   void enterDrop_function(plsqlParser.Drop_functionContext var1);

   void exitDrop_function(plsqlParser.Drop_functionContext var1);

   void enterAlter_function(plsqlParser.Alter_functionContext var1);

   void exitAlter_function(plsqlParser.Alter_functionContext var1);

   void enterCreate_function_body(plsqlParser.Create_function_bodyContext var1);

   void exitCreate_function_body(plsqlParser.Create_function_bodyContext var1);

   void enterParallel_enable_clause(plsqlParser.Parallel_enable_clauseContext var1);

   void exitParallel_enable_clause(plsqlParser.Parallel_enable_clauseContext var1);

   void enterPartition_by_clause(plsqlParser.Partition_by_clauseContext var1);

   void exitPartition_by_clause(plsqlParser.Partition_by_clauseContext var1);

   void enterResult_cache_clause(plsqlParser.Result_cache_clauseContext var1);

   void exitResult_cache_clause(plsqlParser.Result_cache_clauseContext var1);

   void enterRelies_on_part(plsqlParser.Relies_on_partContext var1);

   void exitRelies_on_part(plsqlParser.Relies_on_partContext var1);

   void enterStreaming_clause(plsqlParser.Streaming_clauseContext var1);

   void exitStreaming_clause(plsqlParser.Streaming_clauseContext var1);

   void enterDrop_package(plsqlParser.Drop_packageContext var1);

   void exitDrop_package(plsqlParser.Drop_packageContext var1);

   void enterAlter_package(plsqlParser.Alter_packageContext var1);

   void exitAlter_package(plsqlParser.Alter_packageContext var1);

   void enterCreate_package(plsqlParser.Create_packageContext var1);

   void exitCreate_package(plsqlParser.Create_packageContext var1);

   void enterPackage_body(plsqlParser.Package_bodyContext var1);

   void exitPackage_body(plsqlParser.Package_bodyContext var1);

   void enterPackage_spec(plsqlParser.Package_specContext var1);

   void exitPackage_spec(plsqlParser.Package_specContext var1);

   void enterPackage_obj_spec(plsqlParser.Package_obj_specContext var1);

   void exitPackage_obj_spec(plsqlParser.Package_obj_specContext var1);

   void enterProcedure_spec(plsqlParser.Procedure_specContext var1);

   void exitProcedure_spec(plsqlParser.Procedure_specContext var1);

   void enterFunction_spec(plsqlParser.Function_specContext var1);

   void exitFunction_spec(plsqlParser.Function_specContext var1);

   void enterPackage_obj_body(plsqlParser.Package_obj_bodyContext var1);

   void exitPackage_obj_body(plsqlParser.Package_obj_bodyContext var1);

   void enterDrop_procedure(plsqlParser.Drop_procedureContext var1);

   void exitDrop_procedure(plsqlParser.Drop_procedureContext var1);

   void enterAlter_procedure(plsqlParser.Alter_procedureContext var1);

   void exitAlter_procedure(plsqlParser.Alter_procedureContext var1);

   void enterCreate_procedure_body(plsqlParser.Create_procedure_bodyContext var1);

   void exitCreate_procedure_body(plsqlParser.Create_procedure_bodyContext var1);

   void enterDrop_trigger(plsqlParser.Drop_triggerContext var1);

   void exitDrop_trigger(plsqlParser.Drop_triggerContext var1);

   void enterAlter_trigger(plsqlParser.Alter_triggerContext var1);

   void exitAlter_trigger(plsqlParser.Alter_triggerContext var1);

   void enterCreate_trigger(plsqlParser.Create_triggerContext var1);

   void exitCreate_trigger(plsqlParser.Create_triggerContext var1);

   void enterTrigger_follows_clause(plsqlParser.Trigger_follows_clauseContext var1);

   void exitTrigger_follows_clause(plsqlParser.Trigger_follows_clauseContext var1);

   void enterTrigger_when_clause(plsqlParser.Trigger_when_clauseContext var1);

   void exitTrigger_when_clause(plsqlParser.Trigger_when_clauseContext var1);

   void enterSimple_dml_trigger(plsqlParser.Simple_dml_triggerContext var1);

   void exitSimple_dml_trigger(plsqlParser.Simple_dml_triggerContext var1);

   void enterFor_each_row(plsqlParser.For_each_rowContext var1);

   void exitFor_each_row(plsqlParser.For_each_rowContext var1);

   void enterCompound_dml_trigger(plsqlParser.Compound_dml_triggerContext var1);

   void exitCompound_dml_trigger(plsqlParser.Compound_dml_triggerContext var1);

   void enterNon_dml_trigger(plsqlParser.Non_dml_triggerContext var1);

   void exitNon_dml_trigger(plsqlParser.Non_dml_triggerContext var1);

   void enterTrigger_body(plsqlParser.Trigger_bodyContext var1);

   void exitTrigger_body(plsqlParser.Trigger_bodyContext var1);

   void enterRoutine_clause(plsqlParser.Routine_clauseContext var1);

   void exitRoutine_clause(plsqlParser.Routine_clauseContext var1);

   void enterCompound_trigger_block(plsqlParser.Compound_trigger_blockContext var1);

   void exitCompound_trigger_block(plsqlParser.Compound_trigger_blockContext var1);

   void enterTiming_point_section(plsqlParser.Timing_point_sectionContext var1);

   void exitTiming_point_section(plsqlParser.Timing_point_sectionContext var1);

   void enterNon_dml_event(plsqlParser.Non_dml_eventContext var1);

   void exitNon_dml_event(plsqlParser.Non_dml_eventContext var1);

   void enterDml_event_clause(plsqlParser.Dml_event_clauseContext var1);

   void exitDml_event_clause(plsqlParser.Dml_event_clauseContext var1);

   void enterDml_event_element(plsqlParser.Dml_event_elementContext var1);

   void exitDml_event_element(plsqlParser.Dml_event_elementContext var1);

   void enterDml_event_nested_clause(plsqlParser.Dml_event_nested_clauseContext var1);

   void exitDml_event_nested_clause(plsqlParser.Dml_event_nested_clauseContext var1);

   void enterReferencing_clause(plsqlParser.Referencing_clauseContext var1);

   void exitReferencing_clause(plsqlParser.Referencing_clauseContext var1);

   void enterReferencing_element(plsqlParser.Referencing_elementContext var1);

   void exitReferencing_element(plsqlParser.Referencing_elementContext var1);

   void enterDrop_type(plsqlParser.Drop_typeContext var1);

   void exitDrop_type(plsqlParser.Drop_typeContext var1);

   void enterAlter_type(plsqlParser.Alter_typeContext var1);

   void exitAlter_type(plsqlParser.Alter_typeContext var1);

   void enterCompile_type_clause(plsqlParser.Compile_type_clauseContext var1);

   void exitCompile_type_clause(plsqlParser.Compile_type_clauseContext var1);

   void enterReplace_type_clause(plsqlParser.Replace_type_clauseContext var1);

   void exitReplace_type_clause(plsqlParser.Replace_type_clauseContext var1);

   void enterAlter_method_spec(plsqlParser.Alter_method_specContext var1);

   void exitAlter_method_spec(plsqlParser.Alter_method_specContext var1);

   void enterAlter_method_element(plsqlParser.Alter_method_elementContext var1);

   void exitAlter_method_element(plsqlParser.Alter_method_elementContext var1);

   void enterAlter_attribute_definition(plsqlParser.Alter_attribute_definitionContext var1);

   void exitAlter_attribute_definition(plsqlParser.Alter_attribute_definitionContext var1);

   void enterAttribute_definition(plsqlParser.Attribute_definitionContext var1);

   void exitAttribute_definition(plsqlParser.Attribute_definitionContext var1);

   void enterAlter_collection_clauses(plsqlParser.Alter_collection_clausesContext var1);

   void exitAlter_collection_clauses(plsqlParser.Alter_collection_clausesContext var1);

   void enterDependent_handling_clause(plsqlParser.Dependent_handling_clauseContext var1);

   void exitDependent_handling_clause(plsqlParser.Dependent_handling_clauseContext var1);

   void enterDependent_exceptions_part(plsqlParser.Dependent_exceptions_partContext var1);

   void exitDependent_exceptions_part(plsqlParser.Dependent_exceptions_partContext var1);

   void enterCreate_type(plsqlParser.Create_typeContext var1);

   void exitCreate_type(plsqlParser.Create_typeContext var1);

   void enterType_definition(plsqlParser.Type_definitionContext var1);

   void exitType_definition(plsqlParser.Type_definitionContext var1);

   void enterObject_type_def(plsqlParser.Object_type_defContext var1);

   void exitObject_type_def(plsqlParser.Object_type_defContext var1);

   void enterObject_as_part(plsqlParser.Object_as_partContext var1);

   void exitObject_as_part(plsqlParser.Object_as_partContext var1);

   void enterObject_under_part(plsqlParser.Object_under_partContext var1);

   void exitObject_under_part(plsqlParser.Object_under_partContext var1);

   void enterNested_table_type_def(plsqlParser.Nested_table_type_defContext var1);

   void exitNested_table_type_def(plsqlParser.Nested_table_type_defContext var1);

   void enterSqlj_object_type(plsqlParser.Sqlj_object_typeContext var1);

   void exitSqlj_object_type(plsqlParser.Sqlj_object_typeContext var1);

   void enterType_body(plsqlParser.Type_bodyContext var1);

   void exitType_body(plsqlParser.Type_bodyContext var1);

   void enterType_body_elements(plsqlParser.Type_body_elementsContext var1);

   void exitType_body_elements(plsqlParser.Type_body_elementsContext var1);

   void enterMap_order_func_declaration(plsqlParser.Map_order_func_declarationContext var1);

   void exitMap_order_func_declaration(plsqlParser.Map_order_func_declarationContext var1);

   void enterSubprog_decl_in_type(plsqlParser.Subprog_decl_in_typeContext var1);

   void exitSubprog_decl_in_type(plsqlParser.Subprog_decl_in_typeContext var1);

   void enterProc_decl_in_type(plsqlParser.Proc_decl_in_typeContext var1);

   void exitProc_decl_in_type(plsqlParser.Proc_decl_in_typeContext var1);

   void enterFunc_decl_in_type(plsqlParser.Func_decl_in_typeContext var1);

   void exitFunc_decl_in_type(plsqlParser.Func_decl_in_typeContext var1);

   void enterConstructor_declaration(plsqlParser.Constructor_declarationContext var1);

   void exitConstructor_declaration(plsqlParser.Constructor_declarationContext var1);

   void enterModifier_clause(plsqlParser.Modifier_clauseContext var1);

   void exitModifier_clause(plsqlParser.Modifier_clauseContext var1);

   void enterObject_member_spec(plsqlParser.Object_member_specContext var1);

   void exitObject_member_spec(plsqlParser.Object_member_specContext var1);

   void enterSqlj_object_type_attr(plsqlParser.Sqlj_object_type_attrContext var1);

   void exitSqlj_object_type_attr(plsqlParser.Sqlj_object_type_attrContext var1);

   void enterElement_spec(plsqlParser.Element_specContext var1);

   void exitElement_spec(plsqlParser.Element_specContext var1);

   void enterElement_spec_options(plsqlParser.Element_spec_optionsContext var1);

   void exitElement_spec_options(plsqlParser.Element_spec_optionsContext var1);

   void enterSubprogram_spec(plsqlParser.Subprogram_specContext var1);

   void exitSubprogram_spec(plsqlParser.Subprogram_specContext var1);

   void enterType_procedure_spec(plsqlParser.Type_procedure_specContext var1);

   void exitType_procedure_spec(plsqlParser.Type_procedure_specContext var1);

   void enterType_function_spec(plsqlParser.Type_function_specContext var1);

   void exitType_function_spec(plsqlParser.Type_function_specContext var1);

   void enterConstructor_spec(plsqlParser.Constructor_specContext var1);

   void exitConstructor_spec(plsqlParser.Constructor_specContext var1);

   void enterMap_order_function_spec(plsqlParser.Map_order_function_specContext var1);

   void exitMap_order_function_spec(plsqlParser.Map_order_function_specContext var1);

   void enterPragma_clause(plsqlParser.Pragma_clauseContext var1);

   void exitPragma_clause(plsqlParser.Pragma_clauseContext var1);

   void enterPragma_elements(plsqlParser.Pragma_elementsContext var1);

   void exitPragma_elements(plsqlParser.Pragma_elementsContext var1);

   void enterType_elements_parameter(plsqlParser.Type_elements_parameterContext var1);

   void exitType_elements_parameter(plsqlParser.Type_elements_parameterContext var1);

   void enterDrop_sequence(plsqlParser.Drop_sequenceContext var1);

   void exitDrop_sequence(plsqlParser.Drop_sequenceContext var1);

   void enterAlter_sequence(plsqlParser.Alter_sequenceContext var1);

   void exitAlter_sequence(plsqlParser.Alter_sequenceContext var1);

   void enterCreate_sequence(plsqlParser.Create_sequenceContext var1);

   void exitCreate_sequence(plsqlParser.Create_sequenceContext var1);

   void enterSequence_spec(plsqlParser.Sequence_specContext var1);

   void exitSequence_spec(plsqlParser.Sequence_specContext var1);

   void enterSequence_start_clause(plsqlParser.Sequence_start_clauseContext var1);

   void exitSequence_start_clause(plsqlParser.Sequence_start_clauseContext var1);

   void enterInvoker_rights_clause(plsqlParser.Invoker_rights_clauseContext var1);

   void exitInvoker_rights_clause(plsqlParser.Invoker_rights_clauseContext var1);

   void enterCompiler_parameters_clause(plsqlParser.Compiler_parameters_clauseContext var1);

   void exitCompiler_parameters_clause(plsqlParser.Compiler_parameters_clauseContext var1);

   void enterCall_spec(plsqlParser.Call_specContext var1);

   void exitCall_spec(plsqlParser.Call_specContext var1);

   void enterJava_spec(plsqlParser.Java_specContext var1);

   void exitJava_spec(plsqlParser.Java_specContext var1);

   void enterC_spec(plsqlParser.C_specContext var1);

   void exitC_spec(plsqlParser.C_specContext var1);

   void enterC_agent_in_clause(plsqlParser.C_agent_in_clauseContext var1);

   void exitC_agent_in_clause(plsqlParser.C_agent_in_clauseContext var1);

   void enterC_parameters_clause(plsqlParser.C_parameters_clauseContext var1);

   void exitC_parameters_clause(plsqlParser.C_parameters_clauseContext var1);

   void enterParameter(plsqlParser.ParameterContext var1);

   void exitParameter(plsqlParser.ParameterContext var1);

   void enterDefault_value_part(plsqlParser.Default_value_partContext var1);

   void exitDefault_value_part(plsqlParser.Default_value_partContext var1);

   void enterDeclare_spec(plsqlParser.Declare_specContext var1);

   void exitDeclare_spec(plsqlParser.Declare_specContext var1);

   void enterVariable_declaration(plsqlParser.Variable_declarationContext var1);

   void exitVariable_declaration(plsqlParser.Variable_declarationContext var1);

   void enterSubtype_declaration(plsqlParser.Subtype_declarationContext var1);

   void exitSubtype_declaration(plsqlParser.Subtype_declarationContext var1);

   void enterCursor_declaration(plsqlParser.Cursor_declarationContext var1);

   void exitCursor_declaration(plsqlParser.Cursor_declarationContext var1);

   void enterParameter_spec(plsqlParser.Parameter_specContext var1);

   void exitParameter_spec(plsqlParser.Parameter_specContext var1);

   void enterException_declaration(plsqlParser.Exception_declarationContext var1);

   void exitException_declaration(plsqlParser.Exception_declarationContext var1);

   void enterPragma_declaration(plsqlParser.Pragma_declarationContext var1);

   void exitPragma_declaration(plsqlParser.Pragma_declarationContext var1);

   void enterRecord_declaration(plsqlParser.Record_declarationContext var1);

   void exitRecord_declaration(plsqlParser.Record_declarationContext var1);

   void enterRecord_type_dec(plsqlParser.Record_type_decContext var1);

   void exitRecord_type_dec(plsqlParser.Record_type_decContext var1);

   void enterField_spec(plsqlParser.Field_specContext var1);

   void exitField_spec(plsqlParser.Field_specContext var1);

   void enterRecord_var_dec(plsqlParser.Record_var_decContext var1);

   void exitRecord_var_dec(plsqlParser.Record_var_decContext var1);

   void enterTable_declaration(plsqlParser.Table_declarationContext var1);

   void exitTable_declaration(plsqlParser.Table_declarationContext var1);

   void enterTable_type_dec(plsqlParser.Table_type_decContext var1);

   void exitTable_type_dec(plsqlParser.Table_type_decContext var1);

   void enterTable_indexed_by_part(plsqlParser.Table_indexed_by_partContext var1);

   void exitTable_indexed_by_part(plsqlParser.Table_indexed_by_partContext var1);

   void enterVarray_type_def(plsqlParser.Varray_type_defContext var1);

   void exitVarray_type_def(plsqlParser.Varray_type_defContext var1);

   void enterTable_var_dec(plsqlParser.Table_var_decContext var1);

   void exitTable_var_dec(plsqlParser.Table_var_decContext var1);

   void enterSeq_of_statements(plsqlParser.Seq_of_statementsContext var1);

   void exitSeq_of_statements(plsqlParser.Seq_of_statementsContext var1);

   void enterLabel_declaration(plsqlParser.Label_declarationContext var1);

   void exitLabel_declaration(plsqlParser.Label_declarationContext var1);

   void enterStatement(plsqlParser.StatementContext var1);

   void exitStatement(plsqlParser.StatementContext var1);

   void enterAssignment_statement(plsqlParser.Assignment_statementContext var1);

   void exitAssignment_statement(plsqlParser.Assignment_statementContext var1);

   void enterContinue_statement(plsqlParser.Continue_statementContext var1);

   void exitContinue_statement(plsqlParser.Continue_statementContext var1);

   void enterExit_statement(plsqlParser.Exit_statementContext var1);

   void exitExit_statement(plsqlParser.Exit_statementContext var1);

   void enterGoto_statement(plsqlParser.Goto_statementContext var1);

   void exitGoto_statement(plsqlParser.Goto_statementContext var1);

   void enterIf_statement(plsqlParser.If_statementContext var1);

   void exitIf_statement(plsqlParser.If_statementContext var1);

   void enterElsif_part(plsqlParser.Elsif_partContext var1);

   void exitElsif_part(plsqlParser.Elsif_partContext var1);

   void enterElse_part(plsqlParser.Else_partContext var1);

   void exitElse_part(plsqlParser.Else_partContext var1);

   void enterLoop_statement(plsqlParser.Loop_statementContext var1);

   void exitLoop_statement(plsqlParser.Loop_statementContext var1);

   void enterCursor_loop_param(plsqlParser.Cursor_loop_paramContext var1);

   void exitCursor_loop_param(plsqlParser.Cursor_loop_paramContext var1);

   void enterForall_statement(plsqlParser.Forall_statementContext var1);

   void exitForall_statement(plsqlParser.Forall_statementContext var1);

   void enterBounds_clause(plsqlParser.Bounds_clauseContext var1);

   void exitBounds_clause(plsqlParser.Bounds_clauseContext var1);

   void enterBetween_bound(plsqlParser.Between_boundContext var1);

   void exitBetween_bound(plsqlParser.Between_boundContext var1);

   void enterLower_bound(plsqlParser.Lower_boundContext var1);

   void exitLower_bound(plsqlParser.Lower_boundContext var1);

   void enterUpper_bound(plsqlParser.Upper_boundContext var1);

   void exitUpper_bound(plsqlParser.Upper_boundContext var1);

   void enterNull_statement(plsqlParser.Null_statementContext var1);

   void exitNull_statement(plsqlParser.Null_statementContext var1);

   void enterRaise_statement(plsqlParser.Raise_statementContext var1);

   void exitRaise_statement(plsqlParser.Raise_statementContext var1);

   void enterReturn_statement(plsqlParser.Return_statementContext var1);

   void exitReturn_statement(plsqlParser.Return_statementContext var1);

   void enterFunction_call(plsqlParser.Function_callContext var1);

   void exitFunction_call(plsqlParser.Function_callContext var1);

   void enterBody(plsqlParser.BodyContext var1);

   void exitBody(plsqlParser.BodyContext var1);

   void enterException_clause(plsqlParser.Exception_clauseContext var1);

   void exitException_clause(plsqlParser.Exception_clauseContext var1);

   void enterException_handler(plsqlParser.Exception_handlerContext var1);

   void exitException_handler(plsqlParser.Exception_handlerContext var1);

   void enterTrigger_block(plsqlParser.Trigger_blockContext var1);

   void exitTrigger_block(plsqlParser.Trigger_blockContext var1);

   void enterBlock(plsqlParser.BlockContext var1);

   void exitBlock(plsqlParser.BlockContext var1);

   void enterSql_statement(plsqlParser.Sql_statementContext var1);

   void exitSql_statement(plsqlParser.Sql_statementContext var1);

   void enterExecute_immediate(plsqlParser.Execute_immediateContext var1);

   void exitExecute_immediate(plsqlParser.Execute_immediateContext var1);

   void enterDynamic_returning_clause(plsqlParser.Dynamic_returning_clauseContext var1);

   void exitDynamic_returning_clause(plsqlParser.Dynamic_returning_clauseContext var1);

   void enterData_manipulation_language_statements(plsqlParser.Data_manipulation_language_statementsContext var1);

   void exitData_manipulation_language_statements(plsqlParser.Data_manipulation_language_statementsContext var1);

   void enterCursor_manipulation_statements(plsqlParser.Cursor_manipulation_statementsContext var1);

   void exitCursor_manipulation_statements(plsqlParser.Cursor_manipulation_statementsContext var1);

   void enterClose_statement(plsqlParser.Close_statementContext var1);

   void exitClose_statement(plsqlParser.Close_statementContext var1);

   void enterOpen_statement(plsqlParser.Open_statementContext var1);

   void exitOpen_statement(plsqlParser.Open_statementContext var1);

   void enterFetch_statement(plsqlParser.Fetch_statementContext var1);

   void exitFetch_statement(plsqlParser.Fetch_statementContext var1);

   void enterOpen_for_statement(plsqlParser.Open_for_statementContext var1);

   void exitOpen_for_statement(plsqlParser.Open_for_statementContext var1);

   void enterTransaction_control_statements(plsqlParser.Transaction_control_statementsContext var1);

   void exitTransaction_control_statements(plsqlParser.Transaction_control_statementsContext var1);

   void enterSet_transaction_command(plsqlParser.Set_transaction_commandContext var1);

   void exitSet_transaction_command(plsqlParser.Set_transaction_commandContext var1);

   void enterSet_constraint_command(plsqlParser.Set_constraint_commandContext var1);

   void exitSet_constraint_command(plsqlParser.Set_constraint_commandContext var1);

   void enterCommit_statement(plsqlParser.Commit_statementContext var1);

   void exitCommit_statement(plsqlParser.Commit_statementContext var1);

   void enterWrite_clause(plsqlParser.Write_clauseContext var1);

   void exitWrite_clause(plsqlParser.Write_clauseContext var1);

   void enterRollback_statement(plsqlParser.Rollback_statementContext var1);

   void exitRollback_statement(plsqlParser.Rollback_statementContext var1);

   void enterSavepoint_statement(plsqlParser.Savepoint_statementContext var1);

   void exitSavepoint_statement(plsqlParser.Savepoint_statementContext var1);

   void enterExplain_statement(plsqlParser.Explain_statementContext var1);

   void exitExplain_statement(plsqlParser.Explain_statementContext var1);

   void enterSelect_statement(plsqlParser.Select_statementContext var1);

   void exitSelect_statement(plsqlParser.Select_statementContext var1);

   void enterSubquery_factoring_clause(plsqlParser.Subquery_factoring_clauseContext var1);

   void exitSubquery_factoring_clause(plsqlParser.Subquery_factoring_clauseContext var1);

   void enterFactoring_element(plsqlParser.Factoring_elementContext var1);

   void exitFactoring_element(plsqlParser.Factoring_elementContext var1);

   void enterSearch_clause(plsqlParser.Search_clauseContext var1);

   void exitSearch_clause(plsqlParser.Search_clauseContext var1);

   void enterCycle_clause(plsqlParser.Cycle_clauseContext var1);

   void exitCycle_clause(plsqlParser.Cycle_clauseContext var1);

   void enterSubquery(plsqlParser.SubqueryContext var1);

   void exitSubquery(plsqlParser.SubqueryContext var1);

   void enterSubquery_operation_part(plsqlParser.Subquery_operation_partContext var1);

   void exitSubquery_operation_part(plsqlParser.Subquery_operation_partContext var1);

   void enterSubquery_basic_elements(plsqlParser.Subquery_basic_elementsContext var1);

   void exitSubquery_basic_elements(plsqlParser.Subquery_basic_elementsContext var1);

   void enterQuery_block(plsqlParser.Query_blockContext var1);

   void exitQuery_block(plsqlParser.Query_blockContext var1);

   void enterSelected_element(plsqlParser.Selected_elementContext var1);

   void exitSelected_element(plsqlParser.Selected_elementContext var1);

   void enterFrom_clause(plsqlParser.From_clauseContext var1);

   void exitFrom_clause(plsqlParser.From_clauseContext var1);

   void enterSelect_list_elements(plsqlParser.Select_list_elementsContext var1);

   void exitSelect_list_elements(plsqlParser.Select_list_elementsContext var1);

   void enterTable_ref_list(plsqlParser.Table_ref_listContext var1);

   void exitTable_ref_list(plsqlParser.Table_ref_listContext var1);

   void enterTable_ref(plsqlParser.Table_refContext var1);

   void exitTable_ref(plsqlParser.Table_refContext var1);

   void enterTable_ref_aux(plsqlParser.Table_ref_auxContext var1);

   void exitTable_ref_aux(plsqlParser.Table_ref_auxContext var1);

   void enterJoin_clause(plsqlParser.Join_clauseContext var1);

   void exitJoin_clause(plsqlParser.Join_clauseContext var1);

   void enterJoin_on_part(plsqlParser.Join_on_partContext var1);

   void exitJoin_on_part(plsqlParser.Join_on_partContext var1);

   void enterJoin_using_part(plsqlParser.Join_using_partContext var1);

   void exitJoin_using_part(plsqlParser.Join_using_partContext var1);

   void enterOuter_join_type(plsqlParser.Outer_join_typeContext var1);

   void exitOuter_join_type(plsqlParser.Outer_join_typeContext var1);

   void enterQuery_partition_clause(plsqlParser.Query_partition_clauseContext var1);

   void exitQuery_partition_clause(plsqlParser.Query_partition_clauseContext var1);

   void enterFlashback_query_clause(plsqlParser.Flashback_query_clauseContext var1);

   void exitFlashback_query_clause(plsqlParser.Flashback_query_clauseContext var1);

   void enterPivot_clause(plsqlParser.Pivot_clauseContext var1);

   void exitPivot_clause(plsqlParser.Pivot_clauseContext var1);

   void enterPivot_element(plsqlParser.Pivot_elementContext var1);

   void exitPivot_element(plsqlParser.Pivot_elementContext var1);

   void enterPivot_for_clause(plsqlParser.Pivot_for_clauseContext var1);

   void exitPivot_for_clause(plsqlParser.Pivot_for_clauseContext var1);

   void enterPivot_in_clause(plsqlParser.Pivot_in_clauseContext var1);

   void exitPivot_in_clause(plsqlParser.Pivot_in_clauseContext var1);

   void enterPivot_in_clause_element(plsqlParser.Pivot_in_clause_elementContext var1);

   void exitPivot_in_clause_element(plsqlParser.Pivot_in_clause_elementContext var1);

   void enterPivot_in_clause_elements(plsqlParser.Pivot_in_clause_elementsContext var1);

   void exitPivot_in_clause_elements(plsqlParser.Pivot_in_clause_elementsContext var1);

   void enterUnpivot_clause(plsqlParser.Unpivot_clauseContext var1);

   void exitUnpivot_clause(plsqlParser.Unpivot_clauseContext var1);

   void enterUnpivot_in_clause(plsqlParser.Unpivot_in_clauseContext var1);

   void exitUnpivot_in_clause(plsqlParser.Unpivot_in_clauseContext var1);

   void enterUnpivot_in_elements(plsqlParser.Unpivot_in_elementsContext var1);

   void exitUnpivot_in_elements(plsqlParser.Unpivot_in_elementsContext var1);

   void enterHierarchical_query_clause(plsqlParser.Hierarchical_query_clauseContext var1);

   void exitHierarchical_query_clause(plsqlParser.Hierarchical_query_clauseContext var1);

   void enterStart_part(plsqlParser.Start_partContext var1);

   void exitStart_part(plsqlParser.Start_partContext var1);

   void enterGroup_by_clause(plsqlParser.Group_by_clauseContext var1);

   void exitGroup_by_clause(plsqlParser.Group_by_clauseContext var1);

   void enterGroup_by_elements(plsqlParser.Group_by_elementsContext var1);

   void exitGroup_by_elements(plsqlParser.Group_by_elementsContext var1);

   void enterRollup_cube_clause(plsqlParser.Rollup_cube_clauseContext var1);

   void exitRollup_cube_clause(plsqlParser.Rollup_cube_clauseContext var1);

   void enterGrouping_sets_clause(plsqlParser.Grouping_sets_clauseContext var1);

   void exitGrouping_sets_clause(plsqlParser.Grouping_sets_clauseContext var1);

   void enterGrouping_sets_elements(plsqlParser.Grouping_sets_elementsContext var1);

   void exitGrouping_sets_elements(plsqlParser.Grouping_sets_elementsContext var1);

   void enterHaving_clause(plsqlParser.Having_clauseContext var1);

   void exitHaving_clause(plsqlParser.Having_clauseContext var1);

   void enterModel_clause(plsqlParser.Model_clauseContext var1);

   void exitModel_clause(plsqlParser.Model_clauseContext var1);

   void enterCell_reference_options(plsqlParser.Cell_reference_optionsContext var1);

   void exitCell_reference_options(plsqlParser.Cell_reference_optionsContext var1);

   void enterReturn_rows_clause(plsqlParser.Return_rows_clauseContext var1);

   void exitReturn_rows_clause(plsqlParser.Return_rows_clauseContext var1);

   void enterReference_model(plsqlParser.Reference_modelContext var1);

   void exitReference_model(plsqlParser.Reference_modelContext var1);

   void enterMain_model(plsqlParser.Main_modelContext var1);

   void exitMain_model(plsqlParser.Main_modelContext var1);

   void enterModel_column_clauses(plsqlParser.Model_column_clausesContext var1);

   void exitModel_column_clauses(plsqlParser.Model_column_clausesContext var1);

   void enterModel_column_partition_part(plsqlParser.Model_column_partition_partContext var1);

   void exitModel_column_partition_part(plsqlParser.Model_column_partition_partContext var1);

   void enterModel_column_list(plsqlParser.Model_column_listContext var1);

   void exitModel_column_list(plsqlParser.Model_column_listContext var1);

   void enterModel_column(plsqlParser.Model_columnContext var1);

   void exitModel_column(plsqlParser.Model_columnContext var1);

   void enterModel_rules_clause(plsqlParser.Model_rules_clauseContext var1);

   void exitModel_rules_clause(plsqlParser.Model_rules_clauseContext var1);

   void enterModel_rules_part(plsqlParser.Model_rules_partContext var1);

   void exitModel_rules_part(plsqlParser.Model_rules_partContext var1);

   void enterModel_rules_element(plsqlParser.Model_rules_elementContext var1);

   void exitModel_rules_element(plsqlParser.Model_rules_elementContext var1);

   void enterCell_assignment(plsqlParser.Cell_assignmentContext var1);

   void exitCell_assignment(plsqlParser.Cell_assignmentContext var1);

   void enterModel_iterate_clause(plsqlParser.Model_iterate_clauseContext var1);

   void exitModel_iterate_clause(plsqlParser.Model_iterate_clauseContext var1);

   void enterUntil_part(plsqlParser.Until_partContext var1);

   void exitUntil_part(plsqlParser.Until_partContext var1);

   void enterOrder_by_clause(plsqlParser.Order_by_clauseContext var1);

   void exitOrder_by_clause(plsqlParser.Order_by_clauseContext var1);

   void enterOrder_by_elements(plsqlParser.Order_by_elementsContext var1);

   void exitOrder_by_elements(plsqlParser.Order_by_elementsContext var1);

   void enterFor_update_clause(plsqlParser.For_update_clauseContext var1);

   void exitFor_update_clause(plsqlParser.For_update_clauseContext var1);

   void enterFor_update_of_part(plsqlParser.For_update_of_partContext var1);

   void exitFor_update_of_part(plsqlParser.For_update_of_partContext var1);

   void enterFor_update_options(plsqlParser.For_update_optionsContext var1);

   void exitFor_update_options(plsqlParser.For_update_optionsContext var1);

   void enterUpdate_statement(plsqlParser.Update_statementContext var1);

   void exitUpdate_statement(plsqlParser.Update_statementContext var1);

   void enterUpdate_set_clause(plsqlParser.Update_set_clauseContext var1);

   void exitUpdate_set_clause(plsqlParser.Update_set_clauseContext var1);

   void enterColumn_based_update_set_clause(plsqlParser.Column_based_update_set_clauseContext var1);

   void exitColumn_based_update_set_clause(plsqlParser.Column_based_update_set_clauseContext var1);

   void enterDelete_statement(plsqlParser.Delete_statementContext var1);

   void exitDelete_statement(plsqlParser.Delete_statementContext var1);

   void enterInsert_statement(plsqlParser.Insert_statementContext var1);

   void exitInsert_statement(plsqlParser.Insert_statementContext var1);

   void enterSingle_table_insert(plsqlParser.Single_table_insertContext var1);

   void exitSingle_table_insert(plsqlParser.Single_table_insertContext var1);

   void enterMulti_table_insert(plsqlParser.Multi_table_insertContext var1);

   void exitMulti_table_insert(plsqlParser.Multi_table_insertContext var1);

   void enterMulti_table_element(plsqlParser.Multi_table_elementContext var1);

   void exitMulti_table_element(plsqlParser.Multi_table_elementContext var1);

   void enterConditional_insert_clause(plsqlParser.Conditional_insert_clauseContext var1);

   void exitConditional_insert_clause(plsqlParser.Conditional_insert_clauseContext var1);

   void enterConditional_insert_when_part(plsqlParser.Conditional_insert_when_partContext var1);

   void exitConditional_insert_when_part(plsqlParser.Conditional_insert_when_partContext var1);

   void enterConditional_insert_else_part(plsqlParser.Conditional_insert_else_partContext var1);

   void exitConditional_insert_else_part(plsqlParser.Conditional_insert_else_partContext var1);

   void enterInsert_into_clause(plsqlParser.Insert_into_clauseContext var1);

   void exitInsert_into_clause(plsqlParser.Insert_into_clauseContext var1);

   void enterValues_clause(plsqlParser.Values_clauseContext var1);

   void exitValues_clause(plsqlParser.Values_clauseContext var1);

   void enterMerge_statement(plsqlParser.Merge_statementContext var1);

   void exitMerge_statement(plsqlParser.Merge_statementContext var1);

   void enterMerge_update_clause(plsqlParser.Merge_update_clauseContext var1);

   void exitMerge_update_clause(plsqlParser.Merge_update_clauseContext var1);

   void enterMerge_element(plsqlParser.Merge_elementContext var1);

   void exitMerge_element(plsqlParser.Merge_elementContext var1);

   void enterMerge_update_delete_part(plsqlParser.Merge_update_delete_partContext var1);

   void exitMerge_update_delete_part(plsqlParser.Merge_update_delete_partContext var1);

   void enterMerge_insert_clause(plsqlParser.Merge_insert_clauseContext var1);

   void exitMerge_insert_clause(plsqlParser.Merge_insert_clauseContext var1);

   void enterSelected_tableview(plsqlParser.Selected_tableviewContext var1);

   void exitSelected_tableview(plsqlParser.Selected_tableviewContext var1);

   void enterLock_table_statement(plsqlParser.Lock_table_statementContext var1);

   void exitLock_table_statement(plsqlParser.Lock_table_statementContext var1);

   void enterWait_nowait_part(plsqlParser.Wait_nowait_partContext var1);

   void exitWait_nowait_part(plsqlParser.Wait_nowait_partContext var1);

   void enterLock_table_element(plsqlParser.Lock_table_elementContext var1);

   void exitLock_table_element(plsqlParser.Lock_table_elementContext var1);

   void enterLock_mode(plsqlParser.Lock_modeContext var1);

   void exitLock_mode(plsqlParser.Lock_modeContext var1);

   void enterGeneral_table_ref(plsqlParser.General_table_refContext var1);

   void exitGeneral_table_ref(plsqlParser.General_table_refContext var1);

   void enterStatic_returning_clause(plsqlParser.Static_returning_clauseContext var1);

   void exitStatic_returning_clause(plsqlParser.Static_returning_clauseContext var1);

   void enterError_logging_clause(plsqlParser.Error_logging_clauseContext var1);

   void exitError_logging_clause(plsqlParser.Error_logging_clauseContext var1);

   void enterError_logging_into_part(plsqlParser.Error_logging_into_partContext var1);

   void exitError_logging_into_part(plsqlParser.Error_logging_into_partContext var1);

   void enterError_logging_reject_part(plsqlParser.Error_logging_reject_partContext var1);

   void exitError_logging_reject_part(plsqlParser.Error_logging_reject_partContext var1);

   void enterDml_table_expression_clause(plsqlParser.Dml_table_expression_clauseContext var1);

   void exitDml_table_expression_clause(plsqlParser.Dml_table_expression_clauseContext var1);

   void enterTable_collection_expression(plsqlParser.Table_collection_expressionContext var1);

   void exitTable_collection_expression(plsqlParser.Table_collection_expressionContext var1);

   void enterSubquery_restriction_clause(plsqlParser.Subquery_restriction_clauseContext var1);

   void exitSubquery_restriction_clause(plsqlParser.Subquery_restriction_clauseContext var1);

   void enterSample_clause(plsqlParser.Sample_clauseContext var1);

   void exitSample_clause(plsqlParser.Sample_clauseContext var1);

   void enterSeed_part(plsqlParser.Seed_partContext var1);

   void exitSeed_part(plsqlParser.Seed_partContext var1);

   void enterCursor_expression(plsqlParser.Cursor_expressionContext var1);

   void exitCursor_expression(plsqlParser.Cursor_expressionContext var1);

   void enterExpression_list(plsqlParser.Expression_listContext var1);

   void exitExpression_list(plsqlParser.Expression_listContext var1);

   void enterCondition(plsqlParser.ConditionContext var1);

   void exitCondition(plsqlParser.ConditionContext var1);

   void enterCondition_wrapper(plsqlParser.Condition_wrapperContext var1);

   void exitCondition_wrapper(plsqlParser.Condition_wrapperContext var1);

   void enterExpression(plsqlParser.ExpressionContext var1);

   void exitExpression(plsqlParser.ExpressionContext var1);

   void enterExpression_wrapper(plsqlParser.Expression_wrapperContext var1);

   void exitExpression_wrapper(plsqlParser.Expression_wrapperContext var1);

   void enterLogical_and_expression(plsqlParser.Logical_and_expressionContext var1);

   void exitLogical_and_expression(plsqlParser.Logical_and_expressionContext var1);

   void enterNegated_expression(plsqlParser.Negated_expressionContext var1);

   void exitNegated_expression(plsqlParser.Negated_expressionContext var1);

   void enterEquality_expression(plsqlParser.Equality_expressionContext var1);

   void exitEquality_expression(plsqlParser.Equality_expressionContext var1);

   void enterMultiset_expression(plsqlParser.Multiset_expressionContext var1);

   void exitMultiset_expression(plsqlParser.Multiset_expressionContext var1);

   void enterMultiset_type(plsqlParser.Multiset_typeContext var1);

   void exitMultiset_type(plsqlParser.Multiset_typeContext var1);

   void enterRelational_expression(plsqlParser.Relational_expressionContext var1);

   void exitRelational_expression(plsqlParser.Relational_expressionContext var1);

   void enterCompound_expression(plsqlParser.Compound_expressionContext var1);

   void exitCompound_expression(plsqlParser.Compound_expressionContext var1);

   void enterLike_type(plsqlParser.Like_typeContext var1);

   void exitLike_type(plsqlParser.Like_typeContext var1);

   void enterLike_escape_part(plsqlParser.Like_escape_partContext var1);

   void exitLike_escape_part(plsqlParser.Like_escape_partContext var1);

   void enterIn_elements(plsqlParser.In_elementsContext var1);

   void exitIn_elements(plsqlParser.In_elementsContext var1);

   void enterBetween_elements(plsqlParser.Between_elementsContext var1);

   void exitBetween_elements(plsqlParser.Between_elementsContext var1);

   void enterConcatenation(plsqlParser.ConcatenationContext var1);

   void exitConcatenation(plsqlParser.ConcatenationContext var1);

   void enterConcatenation_wrapper(plsqlParser.Concatenation_wrapperContext var1);

   void exitConcatenation_wrapper(plsqlParser.Concatenation_wrapperContext var1);

   void enterAdditive_expression(plsqlParser.Additive_expressionContext var1);

   void exitAdditive_expression(plsqlParser.Additive_expressionContext var1);

   void enterMultiply_expression(plsqlParser.Multiply_expressionContext var1);

   void exitMultiply_expression(plsqlParser.Multiply_expressionContext var1);

   void enterDatetime_expression(plsqlParser.Datetime_expressionContext var1);

   void exitDatetime_expression(plsqlParser.Datetime_expressionContext var1);

   void enterInterval_expression(plsqlParser.Interval_expressionContext var1);

   void exitInterval_expression(plsqlParser.Interval_expressionContext var1);

   void enterModel_expression(plsqlParser.Model_expressionContext var1);

   void exitModel_expression(plsqlParser.Model_expressionContext var1);

   void enterModel_expression_element(plsqlParser.Model_expression_elementContext var1);

   void exitModel_expression_element(plsqlParser.Model_expression_elementContext var1);

   void enterSingle_column_for_loop(plsqlParser.Single_column_for_loopContext var1);

   void exitSingle_column_for_loop(plsqlParser.Single_column_for_loopContext var1);

   void enterFor_like_part(plsqlParser.For_like_partContext var1);

   void exitFor_like_part(plsqlParser.For_like_partContext var1);

   void enterFor_increment_decrement_type(plsqlParser.For_increment_decrement_typeContext var1);

   void exitFor_increment_decrement_type(plsqlParser.For_increment_decrement_typeContext var1);

   void enterMulti_column_for_loop(plsqlParser.Multi_column_for_loopContext var1);

   void exitMulti_column_for_loop(plsqlParser.Multi_column_for_loopContext var1);

   void enterUnary_expression(plsqlParser.Unary_expressionContext var1);

   void exitUnary_expression(plsqlParser.Unary_expressionContext var1);

   void enterCase_statement(plsqlParser.Case_statementContext var1);

   void exitCase_statement(plsqlParser.Case_statementContext var1);

   void enterSimple_case_statement(plsqlParser.Simple_case_statementContext var1);

   void exitSimple_case_statement(plsqlParser.Simple_case_statementContext var1);

   void enterSimple_case_when_part(plsqlParser.Simple_case_when_partContext var1);

   void exitSimple_case_when_part(plsqlParser.Simple_case_when_partContext var1);

   void enterSearched_case_statement(plsqlParser.Searched_case_statementContext var1);

   void exitSearched_case_statement(plsqlParser.Searched_case_statementContext var1);

   void enterSearched_case_when_part(plsqlParser.Searched_case_when_partContext var1);

   void exitSearched_case_when_part(plsqlParser.Searched_case_when_partContext var1);

   void enterCase_else_part(plsqlParser.Case_else_partContext var1);

   void exitCase_else_part(plsqlParser.Case_else_partContext var1);

   void enterAtom(plsqlParser.AtomContext var1);

   void exitAtom(plsqlParser.AtomContext var1);

   void enterExpression_or_vector(plsqlParser.Expression_or_vectorContext var1);

   void exitExpression_or_vector(plsqlParser.Expression_or_vectorContext var1);

   void enterVector_expr(plsqlParser.Vector_exprContext var1);

   void exitVector_expr(plsqlParser.Vector_exprContext var1);

   void enterQuantified_expression(plsqlParser.Quantified_expressionContext var1);

   void exitQuantified_expression(plsqlParser.Quantified_expressionContext var1);

   void enterStandard_function(plsqlParser.Standard_functionContext var1);

   void exitStandard_function(plsqlParser.Standard_functionContext var1);

   void enterOver_clause_keyword(plsqlParser.Over_clause_keywordContext var1);

   void exitOver_clause_keyword(plsqlParser.Over_clause_keywordContext var1);

   void enterWithin_or_over_clause_keyword(plsqlParser.Within_or_over_clause_keywordContext var1);

   void exitWithin_or_over_clause_keyword(plsqlParser.Within_or_over_clause_keywordContext var1);

   void enterStandard_prediction_function_keyword(plsqlParser.Standard_prediction_function_keywordContext var1);

   void exitStandard_prediction_function_keyword(plsqlParser.Standard_prediction_function_keywordContext var1);

   void enterOver_clause(plsqlParser.Over_clauseContext var1);

   void exitOver_clause(plsqlParser.Over_clauseContext var1);

   void enterWindowing_clause(plsqlParser.Windowing_clauseContext var1);

   void exitWindowing_clause(plsqlParser.Windowing_clauseContext var1);

   void enterWindowing_type(plsqlParser.Windowing_typeContext var1);

   void exitWindowing_type(plsqlParser.Windowing_typeContext var1);

   void enterWindowing_elements(plsqlParser.Windowing_elementsContext var1);

   void exitWindowing_elements(plsqlParser.Windowing_elementsContext var1);

   void enterUsing_clause(plsqlParser.Using_clauseContext var1);

   void exitUsing_clause(plsqlParser.Using_clauseContext var1);

   void enterUsing_element(plsqlParser.Using_elementContext var1);

   void exitUsing_element(plsqlParser.Using_elementContext var1);

   void enterCollect_order_by_part(plsqlParser.Collect_order_by_partContext var1);

   void exitCollect_order_by_part(plsqlParser.Collect_order_by_partContext var1);

   void enterWithin_or_over_part(plsqlParser.Within_or_over_partContext var1);

   void exitWithin_or_over_part(plsqlParser.Within_or_over_partContext var1);

   void enterCost_matrix_clause(plsqlParser.Cost_matrix_clauseContext var1);

   void exitCost_matrix_clause(plsqlParser.Cost_matrix_clauseContext var1);

   void enterXml_passing_clause(plsqlParser.Xml_passing_clauseContext var1);

   void exitXml_passing_clause(plsqlParser.Xml_passing_clauseContext var1);

   void enterXml_attributes_clause(plsqlParser.Xml_attributes_clauseContext var1);

   void exitXml_attributes_clause(plsqlParser.Xml_attributes_clauseContext var1);

   void enterXml_namespaces_clause(plsqlParser.Xml_namespaces_clauseContext var1);

   void exitXml_namespaces_clause(plsqlParser.Xml_namespaces_clauseContext var1);

   void enterXml_table_column(plsqlParser.Xml_table_columnContext var1);

   void exitXml_table_column(plsqlParser.Xml_table_columnContext var1);

   void enterXml_general_default_part(plsqlParser.Xml_general_default_partContext var1);

   void exitXml_general_default_part(plsqlParser.Xml_general_default_partContext var1);

   void enterXml_multiuse_expression_element(plsqlParser.Xml_multiuse_expression_elementContext var1);

   void exitXml_multiuse_expression_element(plsqlParser.Xml_multiuse_expression_elementContext var1);

   void enterXmlroot_param_version_part(plsqlParser.Xmlroot_param_version_partContext var1);

   void exitXmlroot_param_version_part(plsqlParser.Xmlroot_param_version_partContext var1);

   void enterXmlroot_param_standalone_part(plsqlParser.Xmlroot_param_standalone_partContext var1);

   void exitXmlroot_param_standalone_part(plsqlParser.Xmlroot_param_standalone_partContext var1);

   void enterXmlserialize_param_enconding_part(plsqlParser.Xmlserialize_param_enconding_partContext var1);

   void exitXmlserialize_param_enconding_part(plsqlParser.Xmlserialize_param_enconding_partContext var1);

   void enterXmlserialize_param_version_part(plsqlParser.Xmlserialize_param_version_partContext var1);

   void exitXmlserialize_param_version_part(plsqlParser.Xmlserialize_param_version_partContext var1);

   void enterXmlserialize_param_ident_part(plsqlParser.Xmlserialize_param_ident_partContext var1);

   void exitXmlserialize_param_ident_part(plsqlParser.Xmlserialize_param_ident_partContext var1);

   void enterSql_plus_command(plsqlParser.Sql_plus_commandContext var1);

   void exitSql_plus_command(plsqlParser.Sql_plus_commandContext var1);

   void enterWhenever_command(plsqlParser.Whenever_commandContext var1);

   void exitWhenever_command(plsqlParser.Whenever_commandContext var1);

   void enterSet_command(plsqlParser.Set_commandContext var1);

   void exitSet_command(plsqlParser.Set_commandContext var1);

   void enterExit_command(plsqlParser.Exit_commandContext var1);

   void exitExit_command(plsqlParser.Exit_commandContext var1);

   void enterPrompt_command(plsqlParser.Prompt_commandContext var1);

   void exitPrompt_command(plsqlParser.Prompt_commandContext var1);

   void enterPartition_extension_clause(plsqlParser.Partition_extension_clauseContext var1);

   void exitPartition_extension_clause(plsqlParser.Partition_extension_clauseContext var1);

   void enterColumn_alias(plsqlParser.Column_aliasContext var1);

   void exitColumn_alias(plsqlParser.Column_aliasContext var1);

   void enterTable_alias(plsqlParser.Table_aliasContext var1);

   void exitTable_alias(plsqlParser.Table_aliasContext var1);

   void enterAlias_quoted_string(plsqlParser.Alias_quoted_stringContext var1);

   void exitAlias_quoted_string(plsqlParser.Alias_quoted_stringContext var1);

   void enterWhere_clause(plsqlParser.Where_clauseContext var1);

   void exitWhere_clause(plsqlParser.Where_clauseContext var1);

   void enterCurrent_of_clause(plsqlParser.Current_of_clauseContext var1);

   void exitCurrent_of_clause(plsqlParser.Current_of_clauseContext var1);

   void enterInto_clause(plsqlParser.Into_clauseContext var1);

   void exitInto_clause(plsqlParser.Into_clauseContext var1);

   void enterXml_column_name(plsqlParser.Xml_column_nameContext var1);

   void exitXml_column_name(plsqlParser.Xml_column_nameContext var1);

   void enterCost_class_name(plsqlParser.Cost_class_nameContext var1);

   void exitCost_class_name(plsqlParser.Cost_class_nameContext var1);

   void enterAttribute_name(plsqlParser.Attribute_nameContext var1);

   void exitAttribute_name(plsqlParser.Attribute_nameContext var1);

   void enterSavepoint_name(plsqlParser.Savepoint_nameContext var1);

   void exitSavepoint_name(plsqlParser.Savepoint_nameContext var1);

   void enterRollback_segment_name(plsqlParser.Rollback_segment_nameContext var1);

   void exitRollback_segment_name(plsqlParser.Rollback_segment_nameContext var1);

   void enterTable_var_name(plsqlParser.Table_var_nameContext var1);

   void exitTable_var_name(plsqlParser.Table_var_nameContext var1);

   void enterSchema_name(plsqlParser.Schema_nameContext var1);

   void exitSchema_name(plsqlParser.Schema_nameContext var1);

   void enterRoutine_name(plsqlParser.Routine_nameContext var1);

   void exitRoutine_name(plsqlParser.Routine_nameContext var1);

   void enterPackage_name(plsqlParser.Package_nameContext var1);

   void exitPackage_name(plsqlParser.Package_nameContext var1);

   void enterImplementation_type_name(plsqlParser.Implementation_type_nameContext var1);

   void exitImplementation_type_name(plsqlParser.Implementation_type_nameContext var1);

   void enterParameter_name(plsqlParser.Parameter_nameContext var1);

   void exitParameter_name(plsqlParser.Parameter_nameContext var1);

   void enterReference_model_name(plsqlParser.Reference_model_nameContext var1);

   void exitReference_model_name(plsqlParser.Reference_model_nameContext var1);

   void enterMain_model_name(plsqlParser.Main_model_nameContext var1);

   void exitMain_model_name(plsqlParser.Main_model_nameContext var1);

   void enterAggregate_function_name(plsqlParser.Aggregate_function_nameContext var1);

   void exitAggregate_function_name(plsqlParser.Aggregate_function_nameContext var1);

   void enterQuery_name(plsqlParser.Query_nameContext var1);

   void exitQuery_name(plsqlParser.Query_nameContext var1);

   void enterConstraint_name(plsqlParser.Constraint_nameContext var1);

   void exitConstraint_name(plsqlParser.Constraint_nameContext var1);

   void enterLabel_name(plsqlParser.Label_nameContext var1);

   void exitLabel_name(plsqlParser.Label_nameContext var1);

   void enterType_name(plsqlParser.Type_nameContext var1);

   void exitType_name(plsqlParser.Type_nameContext var1);

   void enterSequence_name(plsqlParser.Sequence_nameContext var1);

   void exitSequence_name(plsqlParser.Sequence_nameContext var1);

   void enterException_name(plsqlParser.Exception_nameContext var1);

   void exitException_name(plsqlParser.Exception_nameContext var1);

   void enterFunction_name(plsqlParser.Function_nameContext var1);

   void exitFunction_name(plsqlParser.Function_nameContext var1);

   void enterProcedure_name(plsqlParser.Procedure_nameContext var1);

   void exitProcedure_name(plsqlParser.Procedure_nameContext var1);

   void enterTrigger_name(plsqlParser.Trigger_nameContext var1);

   void exitTrigger_name(plsqlParser.Trigger_nameContext var1);

   void enterVariable_name(plsqlParser.Variable_nameContext var1);

   void exitVariable_name(plsqlParser.Variable_nameContext var1);

   void enterIndex_name(plsqlParser.Index_nameContext var1);

   void exitIndex_name(plsqlParser.Index_nameContext var1);

   void enterCursor_name(plsqlParser.Cursor_nameContext var1);

   void exitCursor_name(plsqlParser.Cursor_nameContext var1);

   void enterRecord_name(plsqlParser.Record_nameContext var1);

   void exitRecord_name(plsqlParser.Record_nameContext var1);

   void enterCollection_name(plsqlParser.Collection_nameContext var1);

   void exitCollection_name(plsqlParser.Collection_nameContext var1);

   void enterLink_name(plsqlParser.Link_nameContext var1);

   void exitLink_name(plsqlParser.Link_nameContext var1);

   void enterColumn_name(plsqlParser.Column_nameContext var1);

   void exitColumn_name(plsqlParser.Column_nameContext var1);

   void enterTableview_name(plsqlParser.Tableview_nameContext var1);

   void exitTableview_name(plsqlParser.Tableview_nameContext var1);

   void enterChar_set_name(plsqlParser.Char_set_nameContext var1);

   void exitChar_set_name(plsqlParser.Char_set_nameContext var1);

   void enterKeep_clause(plsqlParser.Keep_clauseContext var1);

   void exitKeep_clause(plsqlParser.Keep_clauseContext var1);

   void enterFunction_argument(plsqlParser.Function_argumentContext var1);

   void exitFunction_argument(plsqlParser.Function_argumentContext var1);

   void enterFunction_argument_analytic(plsqlParser.Function_argument_analyticContext var1);

   void exitFunction_argument_analytic(plsqlParser.Function_argument_analyticContext var1);

   void enterFunction_argument_modeling(plsqlParser.Function_argument_modelingContext var1);

   void exitFunction_argument_modeling(plsqlParser.Function_argument_modelingContext var1);

   void enterRespect_or_ignore_nulls(plsqlParser.Respect_or_ignore_nullsContext var1);

   void exitRespect_or_ignore_nulls(plsqlParser.Respect_or_ignore_nullsContext var1);

   void enterArgument(plsqlParser.ArgumentContext var1);

   void exitArgument(plsqlParser.ArgumentContext var1);

   void enterType_spec(plsqlParser.Type_specContext var1);

   void exitType_spec(plsqlParser.Type_specContext var1);

   void enterDatatype(plsqlParser.DatatypeContext var1);

   void exitDatatype(plsqlParser.DatatypeContext var1);

   void enterPrecision_part(plsqlParser.Precision_partContext var1);

   void exitPrecision_part(plsqlParser.Precision_partContext var1);

   void enterNative_datatype_element(plsqlParser.Native_datatype_elementContext var1);

   void exitNative_datatype_element(plsqlParser.Native_datatype_elementContext var1);

   void enterBind_variable(plsqlParser.Bind_variableContext var1);

   void exitBind_variable(plsqlParser.Bind_variableContext var1);

   void enterGeneral_element(plsqlParser.General_elementContext var1);

   void exitGeneral_element(plsqlParser.General_elementContext var1);

   void enterGeneral_element_part(plsqlParser.General_element_partContext var1);

   void exitGeneral_element_part(plsqlParser.General_element_partContext var1);

   void enterTable_element(plsqlParser.Table_elementContext var1);

   void exitTable_element(plsqlParser.Table_elementContext var1);

   void enterConstant(plsqlParser.ConstantContext var1);

   void exitConstant(plsqlParser.ConstantContext var1);

   void enterNumeric(plsqlParser.NumericContext var1);

   void exitNumeric(plsqlParser.NumericContext var1);

   void enterNumeric_negative(plsqlParser.Numeric_negativeContext var1);

   void exitNumeric_negative(plsqlParser.Numeric_negativeContext var1);

   void enterQuoted_string(plsqlParser.Quoted_stringContext var1);

   void exitQuoted_string(plsqlParser.Quoted_stringContext var1);

   void enterId(plsqlParser.IdContext var1);

   void exitId(plsqlParser.IdContext var1);

   void enterId_expression(plsqlParser.Id_expressionContext var1);

   void exitId_expression(plsqlParser.Id_expressionContext var1);

   void enterNot_equal_op(plsqlParser.Not_equal_opContext var1);

   void exitNot_equal_op(plsqlParser.Not_equal_opContext var1);

   void enterGreater_than_or_equals_op(plsqlParser.Greater_than_or_equals_opContext var1);

   void exitGreater_than_or_equals_op(plsqlParser.Greater_than_or_equals_opContext var1);

   void enterLess_than_or_equals_op(plsqlParser.Less_than_or_equals_opContext var1);

   void exitLess_than_or_equals_op(plsqlParser.Less_than_or_equals_opContext var1);

   void enterConcatenation_op(plsqlParser.Concatenation_opContext var1);

   void exitConcatenation_op(plsqlParser.Concatenation_opContext var1);

   void enterOuter_join_sign(plsqlParser.Outer_join_signContext var1);

   void exitOuter_join_sign(plsqlParser.Outer_join_signContext var1);

   void enterRegular_id(plsqlParser.Regular_idContext var1);

   void exitRegular_id(plsqlParser.Regular_idContext var1);
}
