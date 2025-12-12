import { ProviderStore, updateProviderDetails } from "../reducer/provider"

export const updateProviderData = <K extends keyof ProviderStore>(key: K, value: ProviderStore[K]) => {
    return updateProviderDetails({
        key,
        value
    })
}