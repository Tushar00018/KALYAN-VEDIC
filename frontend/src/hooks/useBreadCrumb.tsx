import { useDispatch, useSelector } from "react-redux";
import { updateCommonDataAction } from "src/store/actions/commonData";
import { addBreadCrumb, BreadCrumb, clearBreadCrum } from "src/store/reducer/common";
import { RootState } from "src/store/store";

export const useBreadCrumb = () => {
    const dispatch = useDispatch();
    const breadCrumb = useSelector((state: RootState) => state.commonDataReducer.breadCrumb);

    const truncateLastBread = () => {
        const data = breadCrumb.slice(0, breadCrumb.length-1);
        dispatch(updateCommonDataAction('breadCrumb', data));
    }

    const updateCrumbs = (bread: any) => {
        const isBreadPresent = breadCrumb.find((breadd: BreadCrumb) => breadd.title === bread.title);
        !isBreadPresent && dispatch(addBreadCrumb(bread));
    };

    const deleteCrumbs = () => {
        dispatch(clearBreadCrum());
    };

    return { truncateLastBread, updateCrumbs, deleteCrumbs };
}