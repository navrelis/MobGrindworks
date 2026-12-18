package com.navrelis.obscurasmobgrinder.machine;

/** A block entity whose screen has buttons. Ids are constants on its menu class. */
public interface MachineButtons {
	/** Server side, after the sender was validated. Unknown ids are ignored. */
	void pressButton(int button);
}
