package page.support;

import common.pack.PackData;
import common.pack.Source;
import common.pack.UserProfile;
import main.Opts;


//Checks whether the user is allowed to export the assets of a pack
public class ExportAccess {
	/**
	 * default pack, editable packs and packs which allow animation export are always allowed.
	 * we just use the same permission as for copy animations since im lazy
	 * other packs require the password of the pack
	 * @param packId ID of the pack which the asset belongs to
	 * @return {@code true} if the asset can be exported
	 */
	public static boolean check(String packId) {
		PackData pack = packId == null ? null : UserProfile.getPack(packId);

		if (pack == null)
			return false;

		if (pack instanceof PackData.DefPack)
			return true;

		if (!(pack instanceof PackData.UserPack))
			return false;

		PackData.UserPack user = (PackData.UserPack) pack;

		if (user.editable || user.desc.allowAnim)
			return true;

		if (!(user.source instanceof Source.ZipSource))
			return false;

		String pass = Opts.read("Enter the password : ");

		if (pass == null)
			return false;

		if (((Source.ZipSource) user.source).zip.matchKey(pass))
			return true;

		Opts.pop("You typed incorrect password", "Incorrect password");

		return false;
	}
}
