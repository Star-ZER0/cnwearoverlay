package com.google.wear.services.tiles;

/** 保留列表泛型与方法签名引用的类型；回退服务不创建虚假的已安装卡片。 */
public class TileInstance {
    private TileInstance() {}

    public int getId() { return 0; }

    public TileProvider getTileProvider() { return null; }
}
