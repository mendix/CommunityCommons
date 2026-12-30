package communitycommons;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.mockito.ArgumentCaptor;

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
	public void copyAttributesSkipSystemMembersCopiesUuidOfOtherEntities() {
		var source = fakeObject(false, "Name", "__UUID__");
		var target = fakeObject(false, "Name", "__UUID__");

		ORM.copyAttributes(null, source, target, true);

		assertEquals(List.of("Name", "__UUID__"), namesSetOn(target));
	}

	@Test
	public void copyAttributesSkipSystemMembersSkipsUuidForFileDocuments() {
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

    // Unqualified "owner" and "changedBy" should be preserved
		assertEquals(List.of("Name", "owner", "changedBy"), namesSetOn(target));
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
	public void cloneObjectSkipSystemMembersCopiesUuidOfOtherEntities() {
		var source = fakeObject(false, "Name", "__UUID__");
		var target = fakeObject(false);

		assertTrue(ORM.cloneObject(null, source, target, true, false, true));

		assertEquals(List.of("Name", "__UUID__"), namesSetOn(target));
	}

	@Test
	public void cloneObjectSkipSystemMembersSkipsUuidForFileDocuments() {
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

	// mocks

	/** The value of a member is "<name>-value" on the source side. Values set on an object are read back with valuesOf. */
	private static IMendixObject fakeObject(boolean fileDocument, String... memberNames) {
		var meta = mock(IMetaObject.class);
		when(meta.isFileDocument()).thenReturn(fileDocument);
		List<IMetaPrimitive> primitives = new ArrayList<>();
		Map<String, IMendixObjectMember<?>> members = new LinkedHashMap<>();
		for (String name : memberNames) {
			primitives.add(fakePrimitive(name));
			members.put(name, fakeMember(name, name + "-value"));
		}
		doReturn(primitives).when(meta).getMetaPrimitives();

		var object = mock(IMendixObject.class);
		when(object.getMetaObject()).thenReturn(meta);
		when(object.hasMember(anyString())).thenAnswer(call -> members.containsKey(call.getArgument(0)));
		when(object.getValue(any(), anyString())).thenAnswer(call -> {
			var member = members.get(call.<String>getArgument(1));
			return member == null ? null : member.getValue(null);
		});
		doReturn(members).when(object).getMembers(any());
		return object;
	}

	private static Map<String, Object> valuesOf(IMendixObject object) {
		var names = ArgumentCaptor.forClass(String.class);
		var values = ArgumentCaptor.forClass(Object.class);
		verify(object, atLeast(0)).setValue(any(), names.capture(), values.capture());
		var result = new LinkedHashMap<String, Object>();
		for (int i = 0; i < names.getAllValues().size(); i++) {
			result.put(names.getAllValues().get(i), values.getAllValues().get(i));
		}
		return result;
	}

	private static List<String> namesSetOn(IMendixObject object) {
		return new ArrayList<>(valuesOf(object).keySet());
	}

	private static IMetaPrimitive fakePrimitive(String name) {
		var primitive = mock(IMetaPrimitive.class);
		when(primitive.getName()).thenReturn(name);
		when(primitive.isVirtual()).thenReturn(VIRTUAL.equals(name));
		when(primitive.getType()).thenReturn(AUTO_NUMBER.equals(name) ? PrimitiveType.AutoNumber : PrimitiveType.String);
		return primitive;
	}

	@SuppressWarnings("unchecked")
	private static IMendixObjectMember<Object> fakeMember(String name, Object value) {
		var member = mock(IMendixObjectMember.class);
		when(member.getName()).thenReturn(name);
		when(member.isVirtual()).thenReturn(false);
		when(member.getValue(any())).thenReturn(value);
		return member;
	}
}
