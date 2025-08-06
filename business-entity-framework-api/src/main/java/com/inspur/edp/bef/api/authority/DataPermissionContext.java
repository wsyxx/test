//package Inspur.Gsp.Bef.Api.Authority;
//
//import Inspur.Gsp.Cef.Entity.*;
//
//public class DataPermissionContext
//{
//	public String Element;
//	public String AuthorizationId;
//	public String AuthFieldId;
//	public String AuthOp;
//
//	public final Sys.Rac.RunTime.Api.DataPermissionContext ToRacContext(IEntityData data)
//	{
//		Sys.Rac.RunTime.Api.DataPermissionContext tempVar = new Sys.Rac.RunTime.Api.DataPermissionContext();
//		tempVar.AuthFieldId = AuthFieldId;
//		tempVar.AuthOp = AuthOp;
//		tempVar.AuthorizationId = AuthorizationId;
//		tempVar.Data = (String)data.GetValue(Element);
//		return tempVar;
//	}
//}