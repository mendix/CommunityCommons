package communitycommons;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.mendix.systemwideinterfaces.core.IMendixObject;
import com.mendix.systemwideinterfaces.core.IMendixObjectMember;
import com.mendix.systemwideinterfaces.core.meta.IMetaObject;
import com.mendix.systemwideinterfaces.core.meta.IMetaPrimitive;
import com.mendix.systemwideinterfaces.core.meta.IMetaPrimitive.PrimitiveType;

public class ORMTest {

	/** Fake attributes with these names are an AutoNumber and a virtual (calculated) attribute. All others are plain Strings. */
	private static final String AUTO_NUMBER = "AutoNumber";
	private static final String VIRTUAL = "Virtual";

	// copyAttributes with skipSystemMembers

	@Test
	public void copyAttributesSkipsSystemMembersWhenTrue() {
		var source = fakeObject(false, "Name", "createdDate", "changedDate", "Other");
		var target = fakeObject(false, "Name", "createdDate", "changedDate", "Other");

		ORM.copyAttributes(null, source, target, true);

		assertEquals(Map.of("Name", "Name-value", "Other", "Other-value"), valuesOf(target));
	}

	/** __UUID__ is not a system member. A customer entity can have its own attribute with that name. Only FileDocument skips it. */
	@Test
	public void copyAttributesSkipSystemMembersStillCopiesUuidOfOtherEntities() {
		var source = fakeObject(false, "Name", "__UUID__");
		var target = fakeObject(false, "Name", "__UUID__");

		ORM.copyAttributes(null, source, target, true);

		assertEquals(List.of("Name", "__UUID__"), namesSetOn(target));
	}

	@Test
	public void copyAttributesSkipSystemMembersStillSkipsUuidForFileDocuments() {
		var source = fakeObject(true, "Name", "__UUID__");
		var target = fakeObject(true, "Name", "__UUID__");

		ORM.copyAttributes(null, source, target, true);

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	@Test
	public void copyAttributesSkipSystemMembersSkipsOwnerAndChangedBy() {
		var source = fakeObject(false, "Name", "owner", "changedBy", "System.owner", "System.changedBy");
		var target = fakeObject(false, "Name", "owner", "changedBy", "System.owner", "System.changedBy");

		ORM.copyAttributes(null, source, target, true);

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	@Test
	public void copyAttributesSkipSystemMembersThrowsOnNull() {
		var object = fakeObject(false, "Name");

		var sourceNull = assertThrows(IllegalStateException.class, () -> ORM.copyAttributes(null, null, object, true));
		var targetNull = assertThrows(IllegalStateException.class, () -> ORM.copyAttributes(null, object, null, true));

		assertEquals("source is null", sourceNull.getMessage());
		assertEquals("target is null", targetNull.getMessage());
	}

	@Test
	public void copyAttributesSkipSystemMembersCopiesFileDocumentAttributes() {
		for (boolean sourceIsFile : new boolean[] { true, false }) {
			var source = fakeObject(sourceIsFile, "Name", "Size", "__UUID__");
			var target = fakeObject(!sourceIsFile, "Name", "Size", "__UUID__");

			ORM.copyAttributes(null, source, target, true);

			assertEquals(List.of("Name", "Size"), namesSetOn(target));
		}
	}

	@Test
	public void copyAttributesSkipSystemMembersCopiesOnlyCommonAttributes() {
		var source = fakeObject(false, "Name", "OnlyOnSource");
		var target = fakeObject(false, "Name", "OnlyOnTarget");

		ORM.copyAttributes(null, source, target, true);

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	@Test
	public void copyAttributesSkipSystemMembersSkipsAutoNumberAndVirtual() {
		var source = fakeObject(false, "Name", AUTO_NUMBER, VIRTUAL);
		var target = fakeObject(false, "Name", AUTO_NUMBER, VIRTUAL);

		ORM.copyAttributes(null, source, target, true);

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	/** Existing microflow calls do not fill in the optional parameter, so null must keep the old behaviour. */
	@Test
	public void copyAttributesCopiesSystemMembersWhenFalseOrEmpty() {
		for (Boolean skipSystemMembers : new Boolean[] { false, null }) {
			var source = fakeObject(false, "Name", "createdDate", "changedDate", "__UUID__");
			var target = fakeObject(false, "Name", "createdDate", "changedDate", "__UUID__");

			ORM.copyAttributes(null, source, target, skipSystemMembers);

			assertEquals(List.of("Name", "createdDate", "changedDate", "__UUID__"), namesSetOn(target));
		}
	}

	// copyAttributes: existing behaviour must not change

	@Test
	public void copyAttributesCopiesEverythingByDefault() {
		var source = fakeObject(false, "Name", "Other", "createdDate", "changedDate", "__UUID__");
		var target = fakeObject(false, "Name", "Other", "createdDate", "changedDate", "__UUID__");

		ORM.copyAttributes(null, source, target);

		assertEquals(List.of("Name", "Other", "createdDate", "changedDate", "__UUID__"), namesSetOn(target));
		assertEquals("Other-value", valuesOf(target).get("Other"));
		assertEquals("createdDate-value", valuesOf(target).get("createdDate"));
	}

	@Test
	public void copyAttributesSkipsUuidForFileDocuments() {
		for (boolean sourceIsFile : new boolean[] { true, false }) {
			var source = fakeObject(sourceIsFile, "Name", "createdDate", "__UUID__");
			var target = fakeObject(!sourceIsFile, "Name", "createdDate", "__UUID__");

			ORM.copyAttributes(null, source, target);

			assertEquals(List.of("Name", "createdDate"), namesSetOn(target));
		}
	}

	@Test
	public void copyAttributesSkipsMembersMissingOnSource() {
		var source = fakeObject(false, "Name");
		var target = fakeObject(false, "Name", "OnlyOnTarget");

		ORM.copyAttributes(null, source, target);

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	@Test
	public void copyAttributesSkipsAutoNumberAndVirtual() {
		var source = fakeObject(false, "Name", AUTO_NUMBER, VIRTUAL);
		var target = fakeObject(false, "Name", AUTO_NUMBER, VIRTUAL);

		ORM.copyAttributes(null, source, target);

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	@Test
	public void copyAttributesThrowsOnNull() {
		var object = fakeObject(false, "Name");

		var sourceNull = assertThrows(IllegalStateException.class, () -> ORM.copyAttributes(null, null, object));
		var targetNull = assertThrows(IllegalStateException.class, () -> ORM.copyAttributes(null, object, null));

		assertEquals("source is null", sourceNull.getMessage());
		assertEquals("target is null", targetNull.getMessage());
	}

	// cloneObject with skipSystemMembers

	@Test
	public void cloneObjectSkipsSystemMembersWhenTrue() {
		var source = fakeObject(false, "Name", "createdDate", "changedDate", "System.owner", "System.changedBy", "Other");
		var target = fakeObject(false);

		assertTrue(ORM.cloneObject(null, source, target, true, false, true));

		assertEquals(Map.of("Name", "Name-value", "Other", "Other-value"), valuesOf(target));
	}

	/** __UUID__ is not a system member. A customer entity can have its own attribute with that name. Only FileDocument skips it. */
	@Test
	public void cloneObjectSkipSystemMembersStillCopiesUuidOfOtherEntities() {
		var source = fakeObject(false, "Name", "__UUID__");
		var target = fakeObject(false);

		assertTrue(ORM.cloneObject(null, source, target, true, false, true));

		assertEquals(List.of("Name", "__UUID__"), namesSetOn(target));
	}

	@Test
	public void cloneObjectSkipSystemMembersStillSkipsUuidForFileDocuments() {
		var source = fakeObject(true, "Name", "__UUID__");
		var target = fakeObject(true);

		assertTrue(ORM.cloneObject(null, source, target, true, false, true));

		assertEquals(List.of("Name"), namesSetOn(target));
	}

	/** Existing microflow calls do not fill in the optional parameter, so null must keep the old behaviour. */
	@Test
	public void cloneObjectCopiesSystemMembersWhenFalseOrEmpty() {
		for (Boolean skipSystemMembers : new Boolean[] { false, null }) {
			var source = fakeObject(false, "Name", "createdDate", "changedDate", "__UUID__", "System.owner", "System.changedBy");
			var target = fakeObject(false);

			assertTrue(ORM.cloneObject(null, source, target, true, false, skipSystemMembers));

			assertEquals(List.of("Name", "createdDate", "changedDate", "__UUID__", "System.owner", "System.changedBy"), namesSetOn(target));
		}
	}

	@Test
	public void cloneObjectSkipsUuidForFileDocuments() {
		var source = fakeObject(true, "Name", "createdDate", "__UUID__");
		var target = fakeObject(true);

		ORM.cloneObject(null, source, target, true);

		assertEquals(List.of("Name", "createdDate"), namesSetOn(target));
	}

	// cloneObject: existing behaviour must not change

	@Test
	public void cloneObjectCopiesEverythingByDefault() {
		var source = fakeObject(false, "Name", "createdDate", "changedDate", "__UUID__", "System.owner", "System.changedBy");
		var target = fakeObject(false);

		assertTrue(ORM.cloneObject(null, source, target, true));

		assertEquals(List.of("Name", "createdDate", "changedDate", "__UUID__", "System.owner", "System.changedBy"), namesSetOn(target));
	}

	// fakes

	/** Value of a member is "<name>-value" on the source side. Setting a value on an object records it. */
	private static IMendixObject fakeObject(boolean fileDocument, String... memberNames) {
		var values = new LinkedHashMap<String, Object>();
		var sourceValues = new LinkedHashMap<String, Object>();
		for (String name : memberNames) {
			sourceValues.put(name, name + "-value");
		}

		IMetaObject meta = (IMetaObject) Proxy.newProxyInstance(
				ORMTest.class.getClassLoader(), new Class<?>[] { IMetaObject.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "isFileDocument":
						return fileDocument;
					case "getMetaPrimitives":
						List<IMetaPrimitive> primitives = new ArrayList<>();
						for (String name : memberNames) {
							primitives.add(fakePrimitive(name));
						}
						return primitives;
					default:
						return defaultFor(proxy, method.getName(), args);
					}
				});

		return (IMendixObject) Proxy.newProxyInstance(
				ORMTest.class.getClassLoader(), new Class<?>[] { IMendixObject.class, ValueHolder.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getMetaObject":
						return meta;
					case "hasMember":
						return sourceValues.containsKey(args[0]);
					case "getValue":
						return sourceValues.get(args[1]);
					case "setValue":
						values.put((String) args[1], args[2]);
						return null;
					case "getMembers":
						Map<String, IMendixObjectMember<?>> members = new LinkedHashMap<>();
						for (String name : memberNames) {
							members.put(name, fakeMember(name, sourceValues.get(name)));
						}
						return members;
					case "values":
						return values;
					default:
						return defaultFor(proxy, method.getName(), args);
					}
				});
	}

	/** Marker interface so the test can read back the recorded values from the proxy. */
	public interface ValueHolder {
		Map<String, Object> values();
	}

	private static Map<String, Object> valuesOf(IMendixObject object) {
		return ((ValueHolder) object).values();
	}

	private static List<String> namesSetOn(IMendixObject object) {
		return new ArrayList<>(valuesOf(object).keySet());
	}

	private static IMetaPrimitive fakePrimitive(String name) {
		return (IMetaPrimitive) Proxy.newProxyInstance(
				ORMTest.class.getClassLoader(), new Class<?>[] { IMetaPrimitive.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getName":
						return name;
					case "isVirtual":
						return VIRTUAL.equals(name);
					case "getType":
						return AUTO_NUMBER.equals(name) ? PrimitiveType.AutoNumber : PrimitiveType.String;
					default:
						return defaultFor(proxy, method.getName(), args);
					}
				});
	}

	@SuppressWarnings("unchecked")
	private static IMendixObjectMember<Object> fakeMember(String name, Object value) {
		return (IMendixObjectMember<Object>) Proxy.newProxyInstance(
				ORMTest.class.getClassLoader(), new Class<?>[] { IMendixObjectMember.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getName":
						return name;
					case "isVirtual":
						return false;
					case "getValue":
						return value;
					default:
						return defaultFor(proxy, method.getName(), args);
					}
				});
	}

	private static Object defaultFor(Object proxy, String methodName, Object[] args) {
		switch (methodName) {
		case "toString":
			return "fake";
		case "hashCode":
			return System.identityHashCode(proxy);
		case "equals":
			return proxy == args[0];
		default:
			throw new UnsupportedOperationException(methodName);
		}
	}
}
