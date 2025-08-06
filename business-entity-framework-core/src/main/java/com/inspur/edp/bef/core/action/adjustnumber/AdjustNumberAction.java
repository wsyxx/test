//package com.inspur.edp.bef.core.action.adjustnumber;
//
//import com.inspur.edp.bef.api.action.VoidActionResult;
//import com.inspur.edp.bef.spi.action.AbstractAction;
//
//public class AdjustNumberAction extends AbstractAction<VoidActionResult>
//{
//	private AdjustNumberActionContext context;
//
//	//记录保存时生成的字段列表和新增时生成的字段列表
//	private String[] fieldsOnSave = new String[] { "code1", "code2" };
//	private String[] fieldsOnCreate = new String[] { "code3", "code4" };
//
//	public AdjustNumberAction(AdjustNumberActionContext context)
//	{
////		DataValidator.checkForNullReference(context, "context");
//		this.context = context;
//	}
//
//	@Override
//	protected void execute()
//	{
//		throw new RuntimeException();
//	}
//}