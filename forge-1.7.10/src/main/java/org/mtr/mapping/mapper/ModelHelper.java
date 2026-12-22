package org.mtr.mapping.mapper;

import org.mtr.mapping.tool.DummyInterface;

public interface ModelHelper extends DummyInterface {

	void render(GraphicsHolder graphicsHolder, int light, int overlay, float red, float green, float blue, float alpha);
}
