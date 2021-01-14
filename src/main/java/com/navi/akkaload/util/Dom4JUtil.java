package com.navi.akkaload.util;

import org.dom4j.Element;


public class Dom4JUtil {
	/**
	 * 根据结点名称获取XML中的对应的值，当XML中对应值为空时，返回默认值有如下3种：   
	 * (1).数字类型：返回  0 
	 * (2).字符类型：返回 "" 
	 * (3).时间类型：返回 2037-01-01 00:00:00 
	 * 
	 * @param element:dom4j 中table 分支结点
	 * @param name:xml中结点名称
	 * @param
	 * @return
	 */
	public static String getXmlValue(Element element, String name) {
		Element elem = element.element(name.toLowerCase());
		return elem.getText();
	}
}
