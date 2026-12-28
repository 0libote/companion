import Foundation
import WireKit
import Testing
@testable import FMC_Companion

/// Same case as android StoreAppsTest.kt.
struct StoreAppsTests {
    @Test func aFigosAppDoesNotTakeAnothersName() {
        let watch = StoreApps.Listing(id: "a", slug: "calendar", name: "Calendar", icon: nil, package: nil)
        let figos = StoreApps.Listing(id: "b", slug: "agenda", name: "Calendar", icon: nil, package: nil, device: "figos")
        for all in [[watch, figos], [figos, watch]] {
            let m = StoreApps.index(all)
            #expect(m["calendar"]?.id == "a")
            #expect(m["agenda"]?.id == "b")
        }
    }
}

@MainActor @Test func bundledPageLifetime() throws {
    let suite = UUID().uuidString
    let defaults = try #require(UserDefaults(suiteName: suite))
    defer { defaults.removePersistentDomain(forName: suite) }
    defaults.set("first", forKey: "watch")
    let h = PackageHeader(kind: 0, name: "timer", version: 1, crc: 10)
    let store = StoreApps(defaults: defaults)
    store.savePage("page", for: h.name, header: h)
    #expect(store.storePageNames([h.name]).isEmpty)
    let reopened = StoreApps(defaults: defaults)
    #expect(reopened.page(h.name) == "page")
    reopened.selectWatch("second")
    #expect(reopened.page(h.name) == nil)
    reopened.selectWatch("first")
    reopened.reconcilePages([h])
    #expect(reopened.page(h.name) == "page")
    reopened.savePage(nil, for: h.name)
    #expect(reopened.storePageNames([h.name]) == [h.name])
    for installed in [[PackageHeader(kind: 0, name: h.name, version: 1, crc: 11)], []] {
        reopened.savePage("page", for: h.name, header: h)
        reopened.reconcilePages(installed)
        #expect(StoreApps(defaults: defaults).page(h.name) == nil)
    }
}
