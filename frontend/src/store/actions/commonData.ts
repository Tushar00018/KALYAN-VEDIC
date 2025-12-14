import { CommonData, updateCommonData } from "../reducer/common"

export const updateCommonDataAction = <K extends keyof CommonData>(key: K, value: CommonData[K]) => {
    return updateCommonData({
        key,
        value
    })
}